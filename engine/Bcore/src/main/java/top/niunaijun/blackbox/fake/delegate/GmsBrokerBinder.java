package top.niunaijun.blackbox.fake.delegate;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

import java.io.FileDescriptor;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.utils.Slog;

/**
 * [여러개 수정] 진짜 Google Play 서비스(공간에 설치 안 된 GMS)에 붙는 공간 앱을 살린다.
 *
 * 공간 앱의 GMS 라이브러리는 IGmsServiceBroker.getService(callbacks, GetServiceRequest) 로 서비스를 받는데,
 * GetServiceRequest.callingPackage 에 자기 패키지명(예: com.kakao.talk)을 넣는다. 그런데 실제 호출 uid 는
 * 여러개(호스트)라 GMS 가 "Unknown calling package name" SecurityException 을 돌려주고, 이걸 받은
 * 라이브러리가 메인 스레드에서 터뜨려 앱이 죽는다 (카카오톡·당근·쿠팡·X·토스 등).
 *
 * 그래서 GMS 서비스 바인더를 이걸로 감싸, 요청 안의 패키지명을 호스트 패키지명으로 바꿔 보낸다.
 * 요청은 SafeParcelable 이라 Parcel 을 직접 고쳐 쓴다 (바인더 객체는 appendFrom 으로 그대로 옮긴다).
 */
public class GmsBrokerBinder extends Binder {
    private static final String TAG = "GmsBrokerBinder";
    /** SafeParcelWriter.beginObjectHeader: 0xFFFF0000 | 20293 */
    private static final int SAFE_PARCEL_MAGIC = 0xFFFF4F45;
    /** GetServiceRequest 의 callingPackage 필드 번호 */
    private static final int FIELD_CALLING_PACKAGE = 4;
    /** 이 앞쪽에서만 요청 시작점을 찾는다 (인터페이스 토큰 + 콜백 바인더 다음에 온다) */
    private static final int SCAN_LIMIT = 1024;

    private final IBinder mBase;

    private GmsBrokerBinder(IBinder base) {
        mBase = base;
    }

    public static IBinder wrap(IBinder base) {
        if (base == null || base instanceof GmsBrokerBinder) return base;
        return new GmsBrokerBinder(base);
    }

    @Override
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        Parcel fixed = null;
        try {
            fixed = rewrite(data);
        } catch (Throwable t) {
            Slog.w(TAG, "rewrite failed: " + t);
        }
        if (fixed == null) {
            data.setDataPosition(0);
            return mBase.transact(code, data, reply, flags);
        }
        try {
            return mBase.transact(code, fixed, reply, flags);
        } finally {
            fixed.recycle();
        }
    }

    /**
     * GMS 메신저(IMessenger)로 가는 요청: FCM 토큰 요청 등 cloudmessaging 은 Message 의 Bundle "pkg" 에
     * 자기 패키지명을 넣는다. 실제 호출 uid 는 호스트라 GMS 가 "Invalid caller" 로 거절하므로 호스트 이름으로 바꾼다.
     */
    private Parcel rewriteMessenger(Parcel data, String guest, String host) throws RemoteException {
        data.setDataPosition(0);
        data.enforceInterface(MESSENGER);
        if (data.readInt() == 0) return null;
        android.os.Message m = android.os.Message.CREATOR.createFromParcel(data);
        android.os.Bundle b = m.getData();
        if (b == null || !guest.equals(b.getString("pkg"))) return null;
        b.putString("pkg", host);
        m.setData(b);
        // 토큰 등록·삭제 요청이면 기억해 둔다 (공간을 지울 때 등록도 지우려고: PushRegistrations)
        if (m.what == 1) PushRegistrations.onRequest(BActivityThread.getUserId(), guest, b.getBundle("data"));
        Parcel out = Parcel.obtain();
        out.writeInterfaceToken(MESSENGER);
        out.writeInt(1);
        m.writeToParcel(out, 0);
        out.setDataPosition(0);
        Slog.d(TAG, "messenger pkg -> " + host + " what=" + m.what + " arg1=" + m.arg1 + " keys=" + b.keySet()
                + " data=" + describe(b.getBundle("data")));
        return out;
    }

    private static final String MESSENGER = "android.os.IMessenger";

    /** 로그용: 요청 안의 키 이름과, 비밀이 아닌 몇 개 값만 (토큰·ID 값은 남기지 않는다) */
    private static String describe(android.os.Bundle d) {
        if (d == null) return "null";
        StringBuilder sb = new StringBuilder("{");
        for (String k : d.keySet()) {
            sb.append(k);
            if (k.equals("sender") || k.equals("scope") || k.equals("subtype") || k.equals("delete") || k.equals("gmsv")) {
                sb.append('=').append(d.get(k));
            }
            sb.append(',');
        }
        return sb.append('}').toString();
    }

    /** callingPackage 가 공간 앱 이름이면 호스트 이름으로 바꾼 새 Parcel, 아니면 null */
    private Parcel rewrite(Parcel data) throws RemoteException {
        String guest = BActivityThread.getAppPackageName();
        String host = BlackBoxCore.getHostPkg();
        if (guest == null || host == null || guest.equals(host)) return null;
        if (MESSENGER.equals(mBase.getInterfaceDescriptor())) return rewriteMessenger(data, guest, host);
        int size = data.dataSize();
        int limit = Math.min(size - 8, SCAN_LIMIT);
        for (int p = 0; p <= limit; p += 4) {
            data.setDataPosition(p);
            if (data.readInt() != SAFE_PARCEL_MAGIC) continue;
            int objSizePos = data.dataPosition();
            int objSize = data.readInt();
            int objStart = data.dataPosition();
            int objEnd = objStart + objSize;
            if (objSize <= 0 || objEnd > size) continue;
            // 필드를 차례로 훑어 callingPackage 를 찾는다
            int pos = objStart;
            while (pos < objEnd) {
                data.setDataPosition(pos);
                int header = data.readInt();
                int id = header & 0xFFFF;
                int len = (header & 0xFFFF0000) != 0xFFFF0000 ? (header >>> 16) & 0xFFFF : data.readInt();
                int valStart = data.dataPosition();
                int valEnd = valStart + len;
                if (len < 0 || valEnd > objEnd) break;
                if (id == FIELD_CALLING_PACKAGE) {
                    String value = data.readString();
                    if (!guest.equals(value)) return null;
                    return rebuild(data, objSizePos, objSize, pos, valEnd, host);
                }
                pos = valEnd;
            }
        }
        return null;
    }

    private static Parcel rebuild(Parcel data, int objSizePos, int objSize, int fieldStart, int fieldEnd, String host) {
        Parcel out = Parcel.obtain();
        out.appendFrom(data, 0, fieldStart);
        out.writeInt(0xFFFF0000 | FIELD_CALLING_PACKAGE);
        int lenPos = out.dataPosition();
        out.writeInt(0);
        int valStart = out.dataPosition();
        out.writeString(host);
        int valEnd = out.dataPosition();
        out.setDataPosition(lenPos);
        out.writeInt(valEnd - valStart);
        out.setDataPosition(valEnd);
        out.appendFrom(data, fieldEnd, data.dataSize() - fieldEnd);
        int delta = (valEnd - fieldStart) - (fieldEnd - fieldStart);
        int end = out.dataPosition();
        out.setDataPosition(objSizePos);
        out.writeInt(objSize + delta);
        out.setDataPosition(end);
        out.setDataPosition(0);
        Slog.d(TAG, "callingPackage -> " + host);
        return out;
    }

    // 나머지는 진짜 바인더에 그대로 넘긴다

    @Override
    public String getInterfaceDescriptor() {
        try {
            return mBase.getInterfaceDescriptor();
        } catch (RemoteException e) {
            return null;
        }
    }

    @Override
    public IInterface queryLocalInterface(String descriptor) {
        return null;
    }

    @Override
    public boolean pingBinder() {
        return mBase.pingBinder();
    }

    @Override
    public boolean isBinderAlive() {
        return mBase.isBinderAlive();
    }

    @Override
    public void linkToDeath(DeathRecipient recipient, int flags) {
        try {
            mBase.linkToDeath(recipient, flags);
        } catch (RemoteException ignored) {
        }
    }

    @Override
    public boolean unlinkToDeath(DeathRecipient recipient, int flags) {
        try {
            return mBase.unlinkToDeath(recipient, flags);
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public void dump(FileDescriptor fd, String[] args) {
    }
}
