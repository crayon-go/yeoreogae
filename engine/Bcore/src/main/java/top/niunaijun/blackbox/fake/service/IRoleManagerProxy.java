package top.niunaijun.blackbox.fake.service;

import android.os.IBinder;

import java.lang.reflect.Method;

import black.android.os.BRServiceManager;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.fake.hook.BinderInvocationStub;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;
import top.niunaijun.blackbox.utils.Slog;

/**
 * [여러개 추가] RoleManager (Android 10+, "role" 서비스).
 * 공간 앱이 RoleManager.isRoleHeld("기본 브라우저인가") 처럼 자기 패키지 이름으로 물으면 시스템은 호출한 uid(여러개)에
 * 그 패키지가 없어 SecurityException("Package … does not belong to …")을 던졌다. Firefox 는 시작하자마자 이걸 물어
 * 바로 꺼졌다. 공간 앱은 시스템 역할(기본 브라우저·SMS 등)을 가질 수 없으므로 '아니요'로 답한다.
 */
public class IRoleManagerProxy extends BinderInvocationStub {
    public static final String TAG = "IRoleManagerProxy";
    private static final String SERVICE = "role";

    public IRoleManagerProxy() {
        super(BRServiceManager.get().getService(SERVICE));
    }

    @Override
    protected Object getWho() {
        try {
            IBinder binder = BRServiceManager.get().getService(SERVICE);
            if (binder == null) return null;
            Method asInterface = Class.forName("android.app.role.IRoleManager$Stub").getMethod("asInterface", IBinder.class);
            return asInterface.invoke(null, binder);
        } catch (Throwable e) {
            Slog.d(TAG, "getWho error: " + e);
            return null;
        }
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
        if (BRServiceManager.get().getService(SERVICE) != null) {
            replaceSystemService(SERVICE);
        }
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }

    /** isRoleHeldAsUser(roleName, packageName, userId): 여러개 자신이 아니면 false */
    @ProxyMethod("isRoleHeldAsUser")
    public static class IsRoleHeldAsUser extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (args != null && args.length > 1 && args[1] instanceof String
                    && !BlackBoxCore.getHostPkg().equals(args[1])) {
                return false;
            }
            return method.invoke(who, args);
        }
    }
}
