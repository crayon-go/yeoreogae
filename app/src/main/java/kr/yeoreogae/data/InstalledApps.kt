package kr.yeoreogae.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
)

object InstalledApps {
    /** 여러개 자신의 빌드들 (개인용·Play용) — 공간에 넣을 수 없다 */
    private val OWN_PACKAGES = setOf("kr.yeoreogae.app", "com.mintchoco.yeoreogae")

    /** 런처에 아이콘이 있는(실행할 수 있는) 앱 목록. '여러개' 자신은 제외. */
    suspend fun load(context: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val collator = Collator.getInstance(Locale.getDefault())  // 앱 언어 순서대로 (예전엔 늘 한국어 순)
        pm.queryIntentActivities(launcher, 0)
            .asSequence()
            .map { it.activityInfo.applicationInfo }
            // 여러개 자신(개인용·Play용 모두)은 공간에 넣을 수 없다
            .filter { it.packageName != context.packageName && it.packageName !in OWN_PACKAGES }
            .distinctBy { it.packageName }
            .map {
                InstalledApp(
                    packageName = it.packageName,
                    label = it.loadLabel(pm).toString(),
                    isSystem = (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                        (it.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0,
                )
            }
            // 기본 시스템 앱(카메라·시계 등)은 빼고, 직접 설치했거나 업데이트된 앱만 보여 준다
            .filterNot { it.isSystem }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
            .toList()
    }

    /** 라벨을 읽는 데 실패한 것과 원본 패키지가 사라진 것을 구분한다. */
    fun missing(context: Context, packageName: String): Boolean = try {
        context.packageManager.getApplicationInfo(packageName, 0)
        false
    } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
        true
    } catch (_: RuntimeException) {
        false
    }

    fun label(context: Context, packageName: String): String? = runCatching {
        val pm = context.packageManager
        pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
    }.getOrNull()

    fun versionName(context: Context, packageName: String): String? = runCatching {
        context.packageManager.getPackageInfo(packageName, 0).versionName
    }.getOrNull()
}
