package kr.yeoreogae.lock

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import java.util.concurrent.Executor

/**
 * 휴대폰의 지문·얼굴·화면 잠금(PIN·패턴·비밀번호)으로 확인한다. 인증은 시스템이 처리하고 앱은 결과만 받는다.
 * 화면 잠금을 함께 쓰려면 Android 10(API 29) 이상이 필요해 그 아래에서는 잠금 기능을 숨긴다.
 */
object LockAuth {
    val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    /** 화면 잠금이 설정돼 있는지 (없으면 확인할 방법이 없다) */
    fun deviceSecure(ctx: Context): Boolean =
        ctx.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    /**
     * @param ctx 여러개(호스트)의 Context. 공간 프로세스에서는 공간 앱의 Context 대신 이것을 써야
     *   시스템이 '여러개'의 요청으로 받아들인다.
     * @param done 확인되면 true, 취소·실패면 false
     */
    fun prompt(ctx: Context, executor: Executor, title: String, subtitle: String?, done: (Boolean) -> Unit): CancellationSignal {
        val cancel = CancellationSignal()
        if (!supported) { done(false); return cancel }
        val b = BiometricPrompt.Builder(ctx).setTitle(title)
        if (subtitle != null) b.setSubtitle(subtitle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            b.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        } else {
            @Suppress("DEPRECATION") b.setDeviceCredentialAllowed(true)
        }
        var finished = false
        val once = { ok: Boolean -> if (!finished) { finished = true; done(ok) } }
        runCatching {
            b.build().authenticate(cancel, executor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = once(true)
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = once(false)
            })
        }.onFailure { once(false) }
        return cancel
    }
}
