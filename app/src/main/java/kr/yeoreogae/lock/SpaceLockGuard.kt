package kr.yeoreogae.lock

import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import java.io.File
import java.util.WeakHashMap
import kr.yeoreogae.R
import top.niunaijun.blackbox.app.configuration.AppLifecycleCallback

/**
 * 잠근 공간을 지키는 쪽. 공간 프로세스(:p0~) 안에서 돈다.
 *
 * 공간 앱의 화면이 앞에 나올 때마다(홈에서 열기, 바로가기, 알림, 최근 앱 목록 어디로 들어와도) 확인하고,
 * 잠겨 있으면 화면을 가린 뒤 지문·화면 잠금을 묻는다. 한 번 풀면 공간을 쓰는 동안은 그대로이고,
 * 화면이 꺼지거나 공간을 설정의 '다시 잠그기' 시간(SpaceLocks.readGrace, 기본 30초) 이상 벗어났다가 돌아오면 다시 잠긴다.
 *
 * @param host 여러개(호스트)의 Context — 인증 요청은 이걸로 해야 시스템이 받아 준다
 * @param lockFile 메인 프로세스가 쓰는 잠금 목록 (SpaceLocks)
 */
class SpaceLockGuard(private val host: Context, private val lockFile: File) : AppLifecycleCallback() {

    override fun afterApplicationOnCreate(packageName: String, processName: String, application: Application, userId: Int) {
        if (!LockAuth.supported) return
        runCatching { application.registerActivityLifecycleCallbacks(Tracker(packageName, userId)) }
            .onFailure { Log.w(TAG, "register failed", it) }
    }

    private inner class Tracker(pkg: String, userId: Int) : Application.ActivityLifecycleCallbacks {
        private val key = SpaceLocks.key(userId, pkg)
        private var unlocked = false
        private var started = 0
        private var leftAt = 0L
        /** 이미 한 번 쓴 확인(grant) 시각. 같은 확인으로 두 번 풀지 않는다 */
        private var usedGrant = 0L
        private var prompting = false
        /** 잠길 때마다 한 번만 저절로 묻는다 (취소하면 '잠금 풀기'를 눌러 다시 묻게, 계속 뜨지 않게) */
        private var autoAsked = false
        private var wasLocked = false
        private val overlays = WeakHashMap<Activity, Pair<View, Any?>>()
        private val barAppearance = WeakHashMap<Activity, Int>()

        private fun lockedNow() = key in SpaceLocks.read(lockFile)

        override fun onActivityStarted(a: Activity) {
            if (started == 0 && leftAt != 0L && SystemClock.elapsedRealtime() - leftAt >= SpaceLocks.readGrace(lockFile)) relock()
            if (started == 0) leftAt = 0L
            started++
        }

        override fun onActivityStopped(a: Activity) {
            started = (started - 1).coerceAtLeast(0)
            if (started == 0) {
                leftAt = SystemClock.elapsedRealtime()
                // 화면을 끄면 바로 잠근다
                val screenOn = host.getSystemService(PowerManager::class.java)?.isInteractive ?: true
                if (!screenOn) relock()
            }
        }

        override fun onActivityResumed(a: Activity) {
            if (!lockedNow()) { unlocked = true; wasLocked = false; hideAll(); setRecents(a, true); return }
            // 잠근 공간은 최근 앱 목록의 미리보기에 화면 내용이 남지 않게
            setRecents(a, false)
            // 쓰는 도중에 '잠금 켜기'를 했으면 바로 잠근다
            if (!wasLocked) { wasLocked = true; relock() }
            // 여러개 화면에서 방금 본인 확인을 하고 열었으면 다시 묻지 않는다 (LockGate)
            // 확인 한 번에 한 번만 (다시 잠긴 뒤 60초 안에 최근 앱에서 열 때 예전 확인으로 그냥 풀리지 않게)
            val grantAt = SpaceLocks.grantedAt(lockFile, key)
            if (!unlocked && grantAt != null && grantAt != usedGrant) { usedGrant = grantAt; unlocked = true; autoAsked = false; hideAll() }
            if (unlocked) return
            // 화면 잠금이 없어진 폰이면 확인할 방법이 없어 가두지 않는다
            if (!LockAuth.deviceSecure(host)) return
            show(a)
            if (!autoAsked) { autoAsked = true; ask(a) }
        }

        private fun relock() { unlocked = false; autoAsked = false }

        private fun setRecents(a: Activity, enabled: Boolean) {
            if (Build.VERSION.SDK_INT >= 33) runCatching { a.setRecentsScreenshotEnabled(enabled) }
        }

        override fun onActivityDestroyed(a: Activity) { overlays.remove(a); barAppearance.remove(a) }
        override fun onActivityCreated(a: Activity, b: Bundle?) = Unit
        override fun onActivityPaused(a: Activity) = Unit
        override fun onActivitySaveInstanceState(a: Activity, b: Bundle) = Unit

        private fun ask(a: Activity) {
            if (prompting) return
            prompting = true
            val label = runCatching { a.applicationInfo.loadLabel(a.packageManager).toString() }.getOrDefault(host.getString(R.string.lock_fallback_label))
            LockAuth.prompt(host, androidx.core.content.ContextCompat.getMainExecutor(a), host.getString(R.string.lock_prompt_title), host.getString(R.string.lock_prompt_subtitle, label)) { ok ->
                prompting = false
                if (ok) { unlocked = true; autoAsked = false; hideAll() }
            }
        }

        private fun show(a: Activity) {
            if (overlays.containsKey(a)) return
            val decor = a.window?.decorView as? ViewGroup ?: return
            val v = overlayView(a)
            decor.addView(v, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            v.bringToFront()
            v.requestFocus()
            // 뒤로 가기를 누르면 잠금 화면 아래의 앱이 움직이지 않게 공간을 뒤로 보낸다
            var back: Any? = null
            if (Build.VERSION.SDK_INT >= 33) {
                val cb = OnBackInvokedCallback { a.moveTaskToBack(true) }
                a.onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY, cb)
                back = cb
            }
            overlays[a] = v to back
            // 어두운 잠금 화면 위에서 상태 표시줄 아이콘이 보이게 밝게 (풀면 원래대로)
            if (Build.VERSION.SDK_INT >= 30) runCatching {
                val c = a.window.insetsController ?: return@runCatching
                barAppearance[a] = c.systemBarsAppearance and LIGHT_BARS
                c.setSystemBarsAppearance(0, LIGHT_BARS)
            }
        }

        private fun hideAll() {
            for ((a, pair) in overlays.entries.toList()) {
                (pair.first.parent as? ViewGroup)?.removeView(pair.first)
                if (Build.VERSION.SDK_INT >= 33) (pair.second as? OnBackInvokedCallback)?.let {
                    runCatching { a.onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
                }
                val saved = barAppearance.remove(a)
                if (Build.VERSION.SDK_INT >= 30 && saved != null) runCatching {
                    a.window.insetsController?.setSystemBarsAppearance(saved, LIGHT_BARS)
                }
            }
            overlays.clear()
        }

        private fun overlayView(a: Activity): View {
            fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), a.resources.displayMetrics).toInt()
            fun text(s: String, sp: Float, color: Int, bold: Boolean = false) = TextView(a).apply {
                text = s; setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); setTextColor(color); gravity = Gravity.CENTER
                if (bold) paint.isFakeBoldText = true
            }
            val col = LinearLayout(a).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                addView(text("🔒", 44f, Color.WHITE))
                addView(text(host.getString(R.string.lock_overlay_title), 20f, Color.WHITE, bold = true), lp(a, top = dp(16)))
                addView(text(host.getString(R.string.lock_overlay_desc), 14f, 0xFFB9B3D6.toInt()), lp(a, top = dp(8)))
                addView(text(host.getString(R.string.lock_unlock), 16f, Color.WHITE, bold = true).apply {
                    background = GradientDrawable().apply { setColor(0xFF6A4DF4.toInt()); cornerRadius = dp(26).toFloat() }
                    setPadding(dp(32), dp(14), dp(32), dp(14))
                    setOnClickListener { ask(a) }
                }, lp(a, top = dp(32)))
                addView(text(host.getString(R.string.lock_exit), 15f, 0xFFB9B3D6.toInt()).apply {
                    setPadding(dp(24), dp(14), dp(24), dp(14))
                    setOnClickListener { a.moveTaskToBack(true) }
                }, lp(a, top = dp(8)))
            }
            return FrameLayout(a).apply {
                setBackgroundColor(0xFF16131F.toInt())
                isClickable = true
                isFocusable = true
                isFocusableInTouchMode = true
                elevation = 10_000f
                addView(col, FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER,
                ))
            }
        }
    }

    private fun lp(a: Activity, top: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT,
    ).apply { topMargin = top; gravity = Gravity.CENTER_HORIZONTAL }

    companion object {
        private const val TAG = "SpaceLock"
        private const val LIGHT_BARS = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
            android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
    }
}
