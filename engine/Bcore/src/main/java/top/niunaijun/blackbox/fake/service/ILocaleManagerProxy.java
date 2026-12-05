package top.niunaijun.blackbox.fake.service;

import android.os.IBinder;
import android.os.LocaleList;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

import black.android.os.BRServiceManager;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.fake.hook.BinderInvocationStub;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;
import top.niunaijun.blackbox.utils.FileUtils;
import top.niunaijun.blackbox.utils.Slog;

/**
 * [여러개 추가] Android 13+ 앱별 언어(LocaleManager) 가상화.
 *
 * 공간 안의 앱이 LocaleManager.getApplicationLocales(자기 패키지)를 부르면 시스템은 호출자(여러개 uid)가
 * 그 패키지의 주인이 아니라며 SecurityException(READ_APP_SPECIFIC_LOCALES)을 던진다.
 * AppCompat 을 쓰는 앱(예: 피클)은 시작하자마자 이 호출을 해서 멈춰 버리므로,
 * 공간별 언어 설정을 엔진이 직접 보관하고 돌려준다.
 */
public class ILocaleManagerProxy extends BinderInvocationStub {
    public static final String TAG = "ILocaleManagerProxy";
    private static final String SERVICE = "locale";

    public ILocaleManagerProxy() {
        super(BRServiceManager.get().getService(SERVICE));
    }

    @Override
    protected Object getWho() {
        try {
            IBinder binder = BRServiceManager.get().getService(SERVICE);
            if (binder == null) return null;
            Class<?> stub = Class.forName("android.app.ILocaleManager$Stub");
            return stub.getMethod("asInterface", IBinder.class).invoke(null, binder);
        } catch (Exception e) {
            Slog.d(TAG, "getWho error: " + e.getMessage());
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
        IBinder binder = BRServiceManager.get().getService(SERVICE);
        return binder != null && binder != this;
    }

    /** 인자 중 첫 번째 String(패키지 이름) */
    private static String findPackage(Object[] args) {
        if (args == null) return null;
        for (Object a : args) if (a instanceof String) return (String) a;
        return null;
    }

    /** 여러개 자신이 아닌, 공간 안 앱의 패키지에 대한 호출인지 */
    private static boolean isVirtualTarget(String pkg) {
        return pkg != null && !pkg.equals(BlackBoxCore.getHostPkg());
    }

    private static File store(String pkg) {
        File dir = new File(BlackBoxCore.getContext().getFilesDir(), "space_locales");
        FileUtils.mkdirs(dir);
        return new File(dir, BActivityThread.getUserId() + "_" + pkg);
    }

    static LocaleList load(String pkg) {
        try {
            File f = store(pkg);
            if (f.exists()) {
                String tags = new String(FileUtils.toByteArray(f), StandardCharsets.UTF_8).trim();
                if (!tags.isEmpty()) return LocaleList.forLanguageTags(tags);
            }
        } catch (Throwable ignored) {
        }
        return LocaleList.getEmptyLocaleList();
    }

    static void save(String pkg, LocaleList locales) {
        try {
            String tags = locales == null ? "" : locales.toLanguageTags();
            java.io.FileOutputStream out = new java.io.FileOutputStream(store(pkg));
            out.write(tags.getBytes(StandardCharsets.UTF_8));
            out.close();
        } catch (Throwable e) {
            Slog.w(TAG, "save locales failed: " + e);
        }
    }

    @ProxyMethod("getApplicationLocales")
    public static class GetApplicationLocales extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            String pkg = findPackage(args);
            if (isVirtualTarget(pkg)) return load(pkg);
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("setApplicationLocales")
    public static class SetApplicationLocales extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            String pkg = findPackage(args);
            if (isVirtualTarget(pkg)) {
                LocaleList locales = null;
                for (Object a : args) if (a instanceof LocaleList) locales = (LocaleList) a;
                save(pkg, locales);
                return null;
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getOverrideLocaleConfig")
    public static class GetOverrideLocaleConfig extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (isVirtualTarget(findPackage(args))) return null;
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("setOverrideLocaleConfig")
    public static class SetOverrideLocaleConfig extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (isVirtualTarget(findPackage(args))) return null;
            return method.invoke(who, args);
        }
    }
}
