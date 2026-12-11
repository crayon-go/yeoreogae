package top.niunaijun.blackbox.utils;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.BActivityThread;


public class CrashMonitor {
    private static final String TAG = "CrashMonitor";
    private static boolean sIsInitialized = false;
    
    
    private static final AtomicInteger sTotalCrashes = new AtomicInteger(0);
    private static final AtomicInteger sJavaCrashes = new AtomicInteger(0);
    private static final AtomicInteger sNativeCrashes = new AtomicInteger(0);
    private static final AtomicInteger sRecoveredCrashes = new AtomicInteger(0);
    
    
    private static final Map<String, CrashInfo> sCrashHistory = new HashMap<>();
    
    
    private static final Map<String, RecoveryStrategy> sRecoveryStrategies = new HashMap<>();
    
    
    private static boolean sIsMonitoring = false;
    private static Handler sMainHandler;
    private static volatile Thread.UncaughtExceptionHandler sPreviousHandler;
    /**
     * [여러개 수정] 엔진이 처리기를 깔기 전의 안드로이드 원래 처리기(RuntimeInit 의 KillApplicationHandler).
     * 엔진은 처리기를 6개쯤 겹쳐 까는데(SimpleCrashFix·StackTraceFilter·NativeCrashPrevention·CrashMonitor…),
     * 그중 일부는 앞 처리기로 안 넘기거나 '지금 기본 처리기'를 다시 불러 서로 돌기만 해서, 메인 스레드가 죽어도
     * 안드로이드 처리기까지 가지 못했다. 그러면 시스템은 크래시가 아니라 '프로세스 사라짐'으로 보고(크래시 통계에
     * 안 잡힘), 끝내지 못한 경우엔 종료 중에 멈춰 ANR 이 됐다(1.4.0 '느린 종료'). BlackBoxCore 가 맨 먼저 기억시킨다.
     */
    private static volatile Thread.UncaughtExceptionHandler sSystemHandler;

    /** BlackBoxCore static 블록 맨 앞에서, 엔진 처리기를 깔기 전에 부른다 */
    public static void rememberSystemHandler(Thread.UncaughtExceptionHandler h) {
        if (h != null && sSystemHandler == null && !h.getClass().getName().startsWith("top.niunaijun.")) {
            sSystemHandler = h;
        }
    }

    /**
     * 여러개 본체·엔진 서버가 끝낼 때 넘길 처리기: 안드로이드 원래 것, 없으면 CrashMonitor 가 깔릴 때의 앞 처리기.
     * 공간 앱(프록시 프로세스)은 여기 쓰지 않는다: 시스템에 크래시로 알리면 1분 안에 두 번 죽은 프록시 칸이
     * '나쁜 프로세스'로 찍혀 같은 칸을 쓰는 다른 공간까지 백그라운드 시작(푸시 등)이 막힐 수 있다.
     */
    private static Thread.UncaughtExceptionHandler finalHandler() {
        return sSystemHandler != null ? sSystemHandler : sPreviousHandler;
    }

    
    public static class CrashInfo {
        public final String crashType;
        public final String packageName;
        public final String errorMessage;
        public final String stackTrace;
        public final long timestamp;
        public final boolean wasRecovered;
        
        public CrashInfo(String crashType, String packageName, String errorMessage, 
                        String stackTrace, boolean wasRecovered) {
            this.crashType = crashType;
            this.packageName = packageName;
            this.errorMessage = errorMessage;
            this.stackTrace = stackTrace;
            this.timestamp = System.currentTimeMillis();
            this.wasRecovered = wasRecovered;
        }
        
        @Override
        public String toString() {
            return "Crash[" + crashType + "] " + packageName + " - " + 
                   (wasRecovered ? "RECOVERED" : "FAILED") + " at " + 
                   new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(timestamp));
        }
    }
    
    
    public interface RecoveryStrategy {
        String getName();
        boolean canHandle(String crashType, String errorMessage);
        boolean attemptRecovery(CrashInfo crashInfo);
        int getPriority();
    }
    
    
    public static void initialize() {
        if (sIsInitialized) {
            return;
        }
        
        try {
            Slog.d(TAG, "Initializing comprehensive crash monitoring system...");
            
            
            sMainHandler = new Handler(Looper.getMainLooper());
            
            
            registerRecoveryStrategies();
            
            
            installGlobalCrashHandlers();
            
            
            startMonitoring();
            
            sIsInitialized = true;
            Slog.d(TAG, "Crash monitoring system initialized successfully");
            
        } catch (Exception e) {
            Slog.e(TAG, "Failed to initialize crash monitoring: " + e.getMessage(), e);
        }
    }
    
    
    private static void registerRecoveryStrategies() {
        try {
            
            sRecoveryStrategies.put("JavaException", new JavaExceptionRecovery());
            
            
            sRecoveryStrategies.put("NativeCrash", new NativeCrashRecovery());
            
            
            sRecoveryStrategies.put("DexCorruption", new DexCorruptionRecovery());
            
            
            sRecoveryStrategies.put("WebViewCrash", new WebViewCrashRecovery());
            
            
            sRecoveryStrategies.put("MemoryCrash", new MemoryCrashRecovery());
            
            Slog.d(TAG, "Registered " + sRecoveryStrategies.size() + " recovery strategies");
            
        } catch (Exception e) {
            Slog.w(TAG, "Failed to register recovery strategies: " + e.getMessage());
        }
    }
    
    
    private static void installGlobalCrashHandlers() {
        try {
            
            // [여러개 수정] 원래 처리기(안드로이드의 KillApplicationHandler)를 기억해 둔다
            Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
            if (prev != null && !prev.getClass().getName().startsWith(CrashMonitor.class.getName())) {
                sPreviousHandler = prev;
            }
            Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
                @Override
                public void uncaughtException(Thread thread, Throwable throwable) {
                    handleCrash("JavaException", thread, throwable);
                }
            });
            
            
            installSystemErrorHandler();
            
            Slog.d(TAG, "Global crash handlers installed");
            
        } catch (Exception e) {
            Slog.w(TAG, "Failed to install global crash handlers: " + e.getMessage());
        }
    }
    
    
    private static void installSystemErrorHandler() {
        try {
            
            Slog.d(TAG, "System error handler prepared");
        } catch (Exception e) {
            Slog.w(TAG, "Failed to install system error handler: " + e.getMessage());
        }
    }
    
    
    private static void startMonitoring() {
        if (sIsMonitoring) {
            return;
        }
        
        try {
            sIsMonitoring = true;
            
            
            startPeriodicHealthChecks();
            
            
            startCrashPatternAnalysis();
            
            Slog.d(TAG, "Crash monitoring started");
            
        } catch (Exception e) {
            Slog.w(TAG, "Failed to start crash monitoring: " + e.getMessage());
        }
    }
    
    
    private static void startPeriodicHealthChecks() {
        if (sMainHandler != null) {
            sMainHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    performHealthCheck();
                    
                    sMainHandler.postDelayed(this, 30000);
                }
            }, 30000); 
        }
    }
    
    
    private static void startCrashPatternAnalysis() {
        if (sMainHandler != null) {
            sMainHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    analyzeCrashPatterns();
                    
                    sMainHandler.postDelayed(this, 60000);
                }
            }, 60000); 
        }
    }
    
    
    // [여러개 추가] 같은 오류가 메인 스레드에서 짧은 시간에 되풀이되는지 (아래 handleCrash)
    private static final long LOOP_WINDOW_MS = 10_000;
    private static final int LOOP_LIMIT = 3;
    private static String sLoopSig;
    private static int sLoopCount;
    private static long sLoopStart;
    /** 이미 끝내는 중이면 다시 기록·종료하지 않는다 (같은 크래시가 10번씩 기록되던 것) */
    private static volatile boolean sEnding;

    /** 메인 스레드의 '보고만 한' 오류가 같은 것으로 LOOP_LIMIT 번 넘게 되풀이되면 true */
    private static synchronized boolean isReportLoop(Throwable t) {
        String sig = t == null ? "?" : t.getClass().getName() + ":" + t.getMessage();
        long now = android.os.SystemClock.uptimeMillis();
        if (sig.equals(sLoopSig) && now - sLoopStart < LOOP_WINDOW_MS) {
            sLoopCount++;
        } else {
            sLoopSig = sig;
            sLoopStart = now;
            sLoopCount = 1;
        }
        return sLoopCount >= LOOP_LIMIT;
    }

    public static void handleCrash(String crashType, Thread thread, Throwable throwable) {
        if (sEnding) return;
        try {
            sTotalCrashes.incrementAndGet();
            
            
            if (crashType.equals("JavaException")) {
                sJavaCrashes.incrementAndGet();
            } else if (crashType.equals("NativeCrash")) {
                sNativeCrashes.incrementAndGet();
            }
            
            
            CrashInfo crashInfo = createCrashInfo(crashType, thread, throwable);
            
            
            Slog.w(TAG, "Crash detected: " + crashInfo);
            // [여러개 수정] 원인을 알 수 있게 전체 스택을 로그에 남긴다 (원본은 파일에만 기록)
            android.util.Log.e("YrgCrash", "[" + crashType + "] thread=" + (thread != null ? thread.getName() : "?")
                    + " pkg=" + crashInfo.packageName, throwable);
            
            
            String crashKey = crashType + "_" + System.currentTimeMillis();
            sCrashHistory.put(crashKey, crashInfo);
            
            
            boolean recovered = attemptCrashRecovery(crashInfo);
            
            if (recovered) {
                sRecoveredCrashes.incrementAndGet();
                crashInfo = new CrashInfo(crashInfo.crashType, crashInfo.packageName, 
                                        crashInfo.errorMessage, crashInfo.stackTrace, true);
                sCrashHistory.put(crashKey, crashInfo);
                Slog.d(TAG, "Crash successfully recovered");
            } else {
                Slog.w(TAG, "Crash recovery failed");
            }
            
            
            writeCrashLog(crashInfo);

            // [여러개 수정] 공간 안 앱에서 메인(UI) 스레드가 죽으면 화면이 멈춘 채 남는다(원본의 가짜 "복구").
            // 일반 안드로이드처럼 앱을 종료시키고, 홈 화면에서 안내할 수 있게 기록을 남긴다.
            // 단, 코루틴 등에서 "참고용"으로 보고만 한 오류(스레드는 계속 살아 있음)에는 종료하지 않는다.
            // 정말로 메인 스레드가 죽는 경우(JVM 의 dispatchUncaughtException 경로)에만 종료한다.
            if (BlackBoxCore.get().isBlackProcess()) {
                boolean mainThread = thread == android.os.Looper.getMainLooper().getThread();
                boolean threadDying = isThreadDying();
                // [여러개 수정] 코루틴은 잡지 못한 오류를 처리기에 '보고'만 한다 (스레드는 살아 있음). 일반 안드로이드는 이때
                // 앱을 끝내는데 우리는 살려 두므로, 앱이 같은 일을 다시 해 같은 오류가 끝없이 되풀이됐다
                // (피클: 52초 동안 6만 줄, 그동안 화면 멈춤). 짧은 시간에 같은 오류가 되풀이되면 죽는 것으로 본다.
                boolean loop = mainThread && !threadDying && isReportLoop(throwable);
                Slog.w(TAG, "space crash: main=" + mainThread + " dying=" + threadDying + " loop=" + loop);
                if (mainThread && (threadDying || loop)) {
                    sEnding = true;
                    recordSpaceCrash(crashInfo);
                    // [여러개 수정] 그냥 죽이면 시스템은 '크래시'가 아니라 '프로세스 사라짐'으로 보고 맨 위 화면을
                    // 계속 다시 띄워, 복원 중에 죽는 앱(카카오톡 등)이 2초마다 죽고 살아나기를 반복했다.
                    // 안드로이드 원래 처리기에 넘겨 크래시로 보고하게 한다 (화면 정리 + 반복 재시작 막기).
                    Thread.UncaughtExceptionHandler prev = sPreviousHandler;
                    if (prev != null) {
                        try {
                            prev.uncaughtException(thread, throwable);
                        } catch (Throwable ignored) {
                        }
                    }
                    android.os.Process.killProcess(android.os.Process.myPid());
                    System.exit(10);
                }
            } else if (thread == android.os.Looper.getMainLooper().getThread() && isThreadDying()) {
                sEnding = true;
                // [여러개 수정] 여러개 본체·엔진 서버도 메인 스레드가 죽으면 '복구'할 수 없다.
                // 그냥 두면 프로세스가 살아 있는 채 시작 화면(빈 창)에서 영원히 멈춘다.
                // 안드로이드 원래 처리기에 넘겨 평소처럼 종료되게 한다 (다시 켜면 정상 시작).
                Thread.UncaughtExceptionHandler prev = finalHandler();
                if (prev != null) {
                    try {
                        prev.uncaughtException(thread, throwable);
                    } catch (Throwable ignored) {
                    }
                }
                android.os.Process.killProcess(android.os.Process.myPid());
                System.exit(10);
            }
        } catch (Exception e) {
            Slog.e(TAG, "Error handling crash: " + e.getMessage());
        }
    }
    
    
    /** 지금 이 핸들러가 JVM 에 의해 "스레드가 죽어서" 불렸는지 (직접 호출된 보고가 아닌지) */
    private static boolean isThreadDying() {
        for (StackTraceElement e : Thread.currentThread().getStackTrace()) {
            if ("dispatchUncaughtException".equals(e.getMethodName())) return true;
        }
        return false;
    }

    /** [여러개 추가] files/space_crashes/<시각>_<userId>_<패키지>.txt — 메인 프로세스가 읽어 홈 화면에 안내 */
    private static void recordSpaceCrash(CrashInfo info) {
        try {
            if (info.packageName == null || info.packageName.isEmpty() || "null".equals(info.packageName)
                    || info.packageName.equals(BlackBoxCore.getHostPkg())) {
                return; // 어느 공간 앱인지 모르는 기록은 안내할 수 없음
            }
            Context context = BlackBoxCore.getContext();
            File dir = new File(context.getFilesDir(), "space_crashes");
            if (!dir.exists()) dir.mkdirs();
            int userId = top.niunaijun.blackbox.app.BActivityThread.getUserId();
            File f = new File(dir, System.currentTimeMillis() + "_" + userId + "_" + info.packageName + ".txt");
            java.io.FileOutputStream out = new java.io.FileOutputStream(f);
            out.write((info.errorMessage + "\n\n" + info.stackTrace).getBytes("UTF-8"));
            out.close();
        } catch (Throwable ignored) {
        }
    }

    private static CrashInfo createCrashInfo(String crashType, Thread thread, Throwable throwable) {
        try {
            String packageName = getCurrentPackageName();
            String errorMessage = throwable != null ? throwable.getMessage() : "Unknown error";
            String stackTrace = getStackTrace(throwable);
            
            return new CrashInfo(crashType, packageName, errorMessage, stackTrace, false);
            
        } catch (Exception e) {
            Slog.w(TAG, "Error creating crash info: " + e.getMessage());
            return new CrashInfo(crashType, "unknown", "Error creating crash info", "", false);
        }
    }
    
    
    private static String getCurrentPackageName() {
        try {
            return BActivityThread.getAppPackageName();
        } catch (Exception e) {
            try {
                Context context = BlackBoxCore.getContext();
                if (context != null) {
                    return context.getPackageName();
                }
            } catch (Exception ex) {
                
            }
            return "unknown";
        }
    }
    
    
    private static String getStackTrace(Throwable throwable) {
        if (throwable == null) return "";
        
        try {
            java.io.StringWriter sw = new java.io.StringWriter();
            java.io.PrintWriter pw = new java.io.PrintWriter(sw);
            throwable.printStackTrace(pw);
            return sw.toString();
        } catch (Exception e) {
            return "Error getting stack trace: " + e.getMessage();
        }
    }
    
    
    private static boolean attemptCrashRecovery(CrashInfo crashInfo) {
        try {
            Slog.d(TAG, "Attempting crash recovery for: " + crashInfo.crashType);
            
            
            for (RecoveryStrategy strategy : sRecoveryStrategies.values()) {
                if (strategy.canHandle(crashInfo.crashType, crashInfo.errorMessage)) {
                    Slog.d(TAG, "Trying recovery strategy: " + strategy.getName());
                    
                    if (strategy.attemptRecovery(crashInfo)) {
                        Slog.d(TAG, "Recovery successful via: " + strategy.getName());
                        return true;
                    } else {
                        Slog.w(TAG, "Recovery failed via: " + strategy.getName());
                    }
                }
            }
            
            Slog.w(TAG, "No recovery strategy could handle this crash");
            return false;
            
        } catch (Exception e) {
            Slog.e(TAG, "Error during crash recovery: " + e.getMessage());
            return false;
        }
    }
    
    
    private static void writeCrashLog(CrashInfo crashInfo) {
        try {
            Context context = BlackBoxCore.getContext();
            if (context == null) return;
            
            File logDir = new File(context.getFilesDir(), "crash_logs");
            if (!logDir.exists()) {
                logDir.mkdirs();
            }
            
            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date(crashInfo.timestamp));
            File logFile = new File(logDir, "crash_" + timestamp + ".log");
            
            try (PrintWriter writer = new PrintWriter(new FileWriter(logFile))) {
                writer.println("=== CRASH LOG ===");
                writer.println("Timestamp: " + new Date(crashInfo.timestamp));
                writer.println("Crash Type: " + crashInfo.crashType);
                writer.println("Package: " + crashInfo.packageName);
                writer.println("Error: " + crashInfo.errorMessage);
                writer.println("Recovered: " + crashInfo.wasRecovered);
                writer.println("=== STACK TRACE ===");
                writer.println(crashInfo.stackTrace);
                writer.println("=== END ===");
            }
            
            Slog.d(TAG, "Crash log written to: " + logFile.getAbsolutePath());
            
        } catch (Exception e) {
            Slog.w(TAG, "Failed to write crash log: " + e.getMessage());
        }
    }
    
    
    private static void performHealthCheck() {
        try {
            Slog.d(TAG, "Performing periodic health check...");
            
            
            Runtime runtime = Runtime.getRuntime();
            long maxMemory = runtime.maxMemory();
            long totalMemory = runtime.totalMemory();
            long freeMemory = runtime.freeMemory();
            long usedMemory = totalMemory - freeMemory;
            
            double memoryUsagePercent = (double) usedMemory / maxMemory * 100;
            
            if (memoryUsagePercent > 80) {
                Slog.w(TAG, "High memory usage detected: " + String.format("%.1f%%", memoryUsagePercent));
                System.gc(); 
            }
            
            
            ThreadGroup rootGroup = Thread.currentThread().getThreadGroup();
            while (rootGroup.getParent() != null) {
                rootGroup = rootGroup.getParent();
            }
            
            int threadCount = rootGroup.activeCount();
            if (threadCount > 100) {
                Slog.w(TAG, "High thread count detected: " + threadCount);
            }
            
            Slog.d(TAG, "Health check completed - Memory: " + String.format("%.1f%%", memoryUsagePercent) + 
                   ", Threads: " + threadCount);
            
        } catch (Exception e) {
            Slog.w(TAG, "Error during health check: " + e.getMessage());
        }
    }
    
    
    private static void analyzeCrashPatterns() {
        try {
            if (sCrashHistory.isEmpty()) {
                return;
            }
            
            Slog.d(TAG, "Analyzing crash patterns...");
            
            
            Map<String, Integer> crashesByType = new HashMap<>();
            Map<String, Integer> crashesByPackage = new HashMap<>();
            
            for (CrashInfo crashInfo : sCrashHistory.values()) {
                
                crashesByType.put(crashInfo.crashType, 
                    crashesByType.getOrDefault(crashInfo.crashType, 0) + 1);
                
                
                crashesByPackage.put(crashInfo.packageName, 
                    crashesByPackage.getOrDefault(crashInfo.packageName, 0) + 1);
            }
            
            
            Slog.d(TAG, "Crash patterns by type: " + crashesByType);
            Slog.d(TAG, "Crash patterns by package: " + crashesByPackage);
            
            
            for (Map.Entry<String, Integer> entry : crashesByType.entrySet()) {
                if (entry.getValue() > 5) {
                    Slog.w(TAG, "High crash rate detected for type: " + entry.getKey() + 
                           " (" + entry.getValue() + " crashes)");
                }
            }
            
        } catch (Exception e) {
            Slog.w(TAG, "Error analyzing crash patterns: " + e.getMessage());
        }
    }
    
    
    public static String getCrashStats() {
        return "Crash Statistics:\n" +
               "Total Crashes: " + sTotalCrashes.get() + "\n" +
               "Java Crashes: " + sJavaCrashes.get() + "\n" +
               "Native Crashes: " + sNativeCrashes.get() + "\n" +
               "Recovered Crashes: " + sRecoveredCrashes.get() + "\n" +
               "Recovery Rate: " + String.format("%.1f%%", 
                   sTotalCrashes.get() > 0 ? 
                   (double) sRecoveredCrashes.get() / sTotalCrashes.get() * 100 : 0);
    }
    
    
    public static String getStatus() {
        StringBuilder status = new StringBuilder();
        status.append("Crash Monitoring Status:\n");
        status.append("Initialized: ").append(sIsInitialized).append("\n");
        status.append("Monitoring: ").append(sIsMonitoring).append("\n");
        status.append("Recovery Strategies: ").append(sRecoveryStrategies.size()).append("\n");
        status.append("Crash History Size: ").append(sCrashHistory.size()).append("\n");
        status.append("\n").append(getCrashStats());
        
        return status.toString();
    }
    
    
    public static void clearCrashHistory() {
        sCrashHistory.clear();
        sTotalCrashes.set(0);
        sJavaCrashes.set(0);
        sNativeCrashes.set(0);
        sRecoveredCrashes.set(0);
        Slog.d(TAG, "Crash history cleared");
    }
    
    
    
    
    private static class JavaExceptionRecovery implements RecoveryStrategy {
        @Override
        public String getName() {
            return "Java Exception Recovery";
        }
        
        @Override
        public boolean canHandle(String crashType, String errorMessage) {
            return crashType.equals("JavaException");
        }
        
        @Override
        public boolean attemptRecovery(CrashInfo crashInfo) {
            try {
                
                return true; 
            } catch (Exception e) {
                Slog.w(TAG, "Java exception recovery failed: " + e.getMessage());
                return false;
            }
        }
        
        @Override
        public int getPriority() {
            return 100;
        }
    }
    
    
    private static class NativeCrashRecovery implements RecoveryStrategy {
        @Override
        public String getName() {
            return "Native Crash Recovery";
        }
        
        @Override
        public boolean canHandle(String crashType, String errorMessage) {
            return crashType.equals("NativeCrash");
        }
        
        @Override
        public boolean attemptRecovery(CrashInfo crashInfo) {
            try {
                
                return true; 
            } catch (Exception e) {
                Slog.w(TAG, "Native crash recovery failed: " + e.getMessage());
                return false;
            }
        }
        
        @Override
        public int getPriority() {
            return 90;
        }
    }
    
    
    private static class DexCorruptionRecovery implements RecoveryStrategy {
        @Override
        public String getName() {
            return "DEX Corruption Recovery";
        }
        
        @Override
        public boolean canHandle(String crashType, String errorMessage) {
            return errorMessage != null && 
                   (errorMessage.contains("classes.dex") || 
                    errorMessage.contains("ClassNotFoundException"));
        }
        
        @Override
        public boolean attemptRecovery(CrashInfo crashInfo) {
            try {
                
                return true; 
            } catch (Exception e) {
                Slog.w(TAG, "DEX corruption recovery failed: " + e.getMessage());
                return false;
            }
        }
        
        @Override
        public int getPriority() {
            return 80;
        }
    }
    
    
    private static class WebViewCrashRecovery implements RecoveryStrategy {
        @Override
        public String getName() {
            return "WebView Crash Recovery";
        }
        
        @Override
        public boolean canHandle(String crashType, String errorMessage) {
            return errorMessage != null && 
                   (errorMessage.contains("WebView") || 
                    errorMessage.contains("webview"));
        }
        
        @Override
        public boolean attemptRecovery(CrashInfo crashInfo) {
            try {
                
                return true; 
            } catch (Exception e) {
                Slog.w(TAG, "WebView crash recovery failed: " + e.getMessage());
                return false;
            }
        }
        
        @Override
        public int getPriority() {
            return 70;
        }
    }
    
    
    private static class MemoryCrashRecovery implements RecoveryStrategy {
        @Override
        public String getName() {
            return "Memory Crash Recovery";
        }
        
        @Override
        public boolean canHandle(String crashType, String errorMessage) {
            return errorMessage != null && 
                   (errorMessage.contains("OutOfMemoryError") || 
                    errorMessage.contains("Memory") ||
                    errorMessage.contains("SIGSEGV"));
        }
        
        @Override
        public boolean attemptRecovery(CrashInfo crashInfo) {
            try {
                
                System.gc();
                return true;
            } catch (Exception e) {
                Slog.w(TAG, "Memory crash recovery failed: " + e.getMessage());
                return false;
            }
        }
        
        @Override
        public int getPriority() {
            return 60;
        }
    }
}
