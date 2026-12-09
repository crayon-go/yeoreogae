package top.niunaijun.blackbox.proxy;

import android.content.BroadcastReceiver;
import android.content.ContentProviderClient;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.os.Process;
import android.os.SystemClock;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.core.env.BEnvironment;
import top.niunaijun.blackbox.core.system.BProcessManagerService;
import top.niunaijun.blackbox.core.system.ProcessRecord;
import top.niunaijun.blackbox.core.system.am.BActivityManagerService;
import top.niunaijun.blackbox.core.system.pm.BPackageManagerService;
import top.niunaijun.blackbox.entity.am.PendingResultData;
import top.niunaijun.blackbox.utils.Slog;

/**
 * [여러개 수정] 공간 앱의 FCM 푸시를 그 공간으로 넘긴다 (엔진 서버 프로세스 :black).
 *
 * 공간 앱의 FCM 토큰은 여러개(호스트) 이름으로 등록된다 (GmsBrokerBinder 가 토큰 요청의 패키지명을 호스트로 보냄).
 * 그래서 앱 서버가 보낸 푸시는 GMS 가 호스트 패키지로 c2dm RECEIVE 방송을 보낸다. 이 수신기가 그걸 받아
 * 보낸 사람(sender) 번호로 등록한 공간 앱을 찾고, 그 공간 프로세스를 띄워 공간 앱 자신의 수신기
 * (Firebase 의 FirebaseInstanceIdReceiver 등)로 같은 인텐트를 보낸다. 알림을 만드는 건 공간 앱 자신이다.
 *
 * 어느 공간인지: 공간 앱의 GMS 토큰 저장 파일(com.google.android.gms.appid.xml)에 "|T|<sender>|" 항목이 있는 공간.
 * 같은 앱 공간이 여럿이고 같은 sender 면 모두에게 보낸다 (공간마다 토큰은 다르지만 받은 방송에는 토큰이 없다).
 */
public class PushRelayReceiver extends BroadcastReceiver {
    private static final String TAG = "PushRelay";
    private static final String ACTION = "com.google.android.c2dm.intent.RECEIVE";
    private static final String GMS_PREFS = "shared_prefs/com.google.android.gms.appid.xml";
    private static final ExecutorService sExecutor = Executors.newSingleThreadExecutor();

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION.equals(intent.getAction())) return;
        String sender = senderOf(intent);
        Slog.d(TAG, "push from=" + intent.getStringExtra("from") + " sender=" + sender + " keys=" + keysOf(intent.getExtras()));
        if (sender == null) return;
        final PendingResult result = goAsync();
        sExecutor.execute(() -> {
            try {
                relay(intent, sender, result);
            } catch (Throwable t) {
                Slog.w(TAG, "relay failed: " + android.util.Log.getStackTraceString(t));
            } finally {
                result.finish();
            }
        });
    }

    /** 보낸 사람 번호: 'from' 이 숫자면 그것, 주제(/topics/..) 등이면 google.c.sender.id */
    private static String senderOf(Intent intent) {
        String id = intent.getStringExtra("google.c.sender.id");
        if (id != null && !id.isEmpty()) return id;
        String from = intent.getStringExtra("from");
        if (from != null && from.matches("\\d+")) return from;
        return null;
    }

    private static void relay(Intent original, String sender, PendingResult result) {
        int delivered = 0;
        File users = BEnvironment.getUserDir(0).getParentFile();
        File[] userDirs = users == null ? null : users.listFiles();
        if (userDirs == null) return;
        String marker = "|T|" + sender + "|";
        for (File userDir : userDirs) {
            int userId;
            try {
                userId = Integer.parseInt(userDir.getName());
            } catch (NumberFormatException e) {
                continue;
            }
            File[] pkgs = userDir.listFiles();
            if (pkgs == null) continue;
            for (File pkgDir : pkgs) {
                File prefs = new File(pkgDir, GMS_PREFS);
                if (!prefs.isFile() || !contains(prefs, marker)) continue;
                if (deliver(original, pkgDir.getName(), userId, result)) delivered++;
            }
        }
        Slog.d(TAG, "sender " + sender + " delivered to " + delivered + " space(s)");
    }

    private static boolean deliver(Intent original, String pkg, int userId, PendingResult result) {
        Intent t = new Intent(original);
        t.setComponent(null);
        t.setPackage(pkg);
        List<ResolveInfo> rs;
        try {
            rs = BPackageManagerService.get().queryBroadcastReceivers(t, 0, null, userId);
        } catch (Throwable e) {
            return false;
        }
        if (rs == null || rs.isEmpty()) return false;
        List<ContentProviderClient> holds = new ArrayList<>();
        try {
            for (ResolveInfo r : rs) {
                // 공간 앱이 꺼져 있으면 띄운다 (엔진 방송은 떠 있는 공간 프로세스에만 간다)
                String p = r.activityInfo.packageName, proc = r.activityInfo.processName;
                ProcessRecord app = BProcessManagerService.get().startProcessLocked(p, proc, userId, -1, Process.myPid());
                if (app != null && (app.bActivityThread == null || !app.bActivityThread.asBinder().isBinderAlive())) {
                    // 기록만 남고 죽은 프로세스: 지우고 새로 띄운다
                    BProcessManagerService.get().killPackageAsUser(p, userId);
                    app = BProcessManagerService.get().startProcessLocked(p, proc, userId, -1, Process.myPid());
                }
                if (app == null) continue;
                // 백그라운드에 오래 있던 공간 프로세스는 시스템이 얼려 둔다(cached app freezer). 얼어 있으면 방송이
                // 실패(DeadObject)하므로, 전달하는 동안 그 프로세스의 프로바이더에 연결을 잡아 시스템이 녹이게 한다.
                // call() 은 하지 않는다 (공간 프로세스는 호출 uid 를 공간 앱 것으로 보여 AttributionSource 검사에 걸림)
                try {
                    ContentProviderClient c = BlackBoxCore.getContext().getContentResolver()
                            .acquireUnstableContentProviderClient(app.getProviderAuthority());
                    if (c != null) holds.add(c);
                } catch (Throwable ignored) {
                }
            }
            PendingResultData prd = new PendingResultData(result);
            // 시스템 방송은 이 수신기가 직접 끝낸다. 공간 쪽 완료는 아무것도 하지 않게 (TYPE_UNREGISTERED)
            prd.mType = 2;
            prd.mToken = null;
            prd.mOrderedHint = false;
            BActivityManagerService.get().scheduleBroadcastReceiver(t, prd, userId);
            Slog.d(TAG, "-> " + pkg + " (space " + userId + ")");
            // 공간 앱이 받아서 알림을 만들 시간 동안 연결을 유지
            if (!holds.isEmpty()) SystemClock.sleep(3000);
            return true;
        } catch (Throwable e) {
            Slog.w(TAG, "deliver " + pkg + " failed: " + e);
            return false;
        } finally {
            for (ContentProviderClient c : holds) {
                try {
                    c.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static boolean contains(File f, String marker) {
        try {
            return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).contains(marker);
        } catch (Throwable e) {
            return false;
        }
    }

    /** 기록에는 키 이름만 (메시지 내용은 남기지 않는다) */
    private static String keysOf(Bundle b) {
        if (b == null) return "[]";
        try {
            return new ArrayList<>(b.keySet()).toString();
        } catch (Throwable t) {
            return "?";
        }
    }
}
