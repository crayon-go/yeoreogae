package kr.yeoreogae.notify

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kr.yeoreogae.data.Space
import top.niunaijun.blackbox.core.system.notification.SpaceMeta

/**
 * 공간별로 떠 있는 알림 개수 (카드 배지에 표시). 키: Space.id
 * 공간 안 앱의 알림은 엔진이 '여러개' 이름으로 다시 띄우면서 extras 에 userId 를 넣어 둔다.
 */
object SpaceNotifications {
    private val _counts = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val counts: StateFlow<Map<Long, Int>> = _counts.asStateFlow()

    fun refresh(context: Context, spaces: List<Space>): Boolean {
        if (spaces.isEmpty()) { _counts.value = emptyMap(); return true }
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        // (userId, 패키지) 별로 센다: 한 공간에 앱이 여럿이면(D9) 앱마다 따로
        val active = runCatching { nm.activeNotifications }.getOrNull() ?: return false
        val byKey = active
            .filter { (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 }
            .mapNotNull { sbn ->
                val x = sbn.notification.extras?.takeIf { it.containsKey(SpaceMeta.EXTRA_USER_ID) } ?: return@mapNotNull null
                x.getInt(SpaceMeta.EXTRA_USER_ID) to x.getString(SpaceMeta.EXTRA_PACKAGE)
            }
            .groupingBy { it }.eachCount()
        val shared = spaces.groupingBy { it.userId }.eachCount()
        _counts.value = spaces.mapNotNull { s ->
            val n = byKey[s.userId to s.packageName]
                // 패키지를 모르는 예전 알림은 그 공간에 앱이 하나일 때만 센다
                ?: byKey[s.userId to null]?.takeIf { shared[s.userId] == 1 }
            n?.let { s.id to it }
        }.toMap()
        return true
    }

    /** 공간을 열면 배지를 바로 지운다 (실제 알림은 앱이 스스로 정리) */
    fun clear(spaceId: Long) {
        _counts.value = _counts.value - spaceId
    }
}
