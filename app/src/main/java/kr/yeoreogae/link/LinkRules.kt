package kr.yeoreogae.link

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 링크 규칙: "이 주소(호스트)는 항상 이 공간에서 연다" (D7).
 * 공유받은 링크의 공간 고르기 창에서 켜고, 설정 → 링크 규칙에서 지운다.
 * 본체 프로세스에서만 쓰므로 SharedPreferences 하나로 충분하다.
 */
object LinkRules {
    private const val FILE = "link_rules"
    private val _rules = MutableStateFlow<Map<String, Long>>(emptyMap())
    /** 호스트 → 공간 id */
    val rules: StateFlow<Map<String, Long>> = _rules.asStateFlow()
    @Volatile private var loaded = false

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private fun load(c: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            _rules.value = prefs(c).all.mapNotNull { (k, v) -> (v as? Long)?.let { k to it } }.toMap()
            loaded = true
        }
    }

    fun all(c: Context): Map<String, Long> { load(c); return _rules.value }

    /** 규칙에 쓸 호스트: 소문자, 앞의 www. 는 뗀다 (www.example.com = example.com) */
    fun hostOf(uri: Uri): String? {
        if (uri.scheme != "http" && uri.scheme != "https") return null
        val h = uri.host?.lowercase()?.trimEnd('.') ?: return null
        return h.removePrefix("www.").takeIf { it.isNotEmpty() }
    }

    /** 이 링크에 맞는 규칙의 공간 id. 정확히 같은 호스트가 먼저, 없으면 상위 도메인 (m.example.com → example.com) */
    fun find(c: Context, uri: Uri): Long? {
        val host = hostOf(uri) ?: return null
        val map = all(c)
        var h = host
        while (true) {
            map[h]?.let { return it }
            val dot = h.indexOf('.')
            if (dot < 0 || h.indexOf('.', dot + 1) < 0) return null // 'com' 같은 맨 끝까지는 안 내려간다
            h = h.substring(dot + 1)
        }
    }

    fun set(c: Context, host: String, spaceId: Long) {
        load(c)
        prefs(c).edit().putLong(host, spaceId).apply()
        _rules.value = _rules.value + (host to spaceId)
    }

    fun remove(c: Context, host: String) {
        load(c)
        prefs(c).edit().remove(host).apply()
        _rules.value = _rules.value - host
    }

    /** 공간을 지웠을 때 그 공간을 가리키던 규칙도 지운다 */
    fun removeSpace(c: Context, spaceId: Long) {
        all(c).filterValues { it == spaceId }.keys.forEach { remove(c, it) }
    }
}
