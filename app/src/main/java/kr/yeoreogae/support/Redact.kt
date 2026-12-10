package kr.yeoreogae.support

/**
 * 오류 기록에 개인 정보가 실리지 않게 가린다 (ErrorLog).
 * 이메일 · 전화번호 · 로그인 토큰(키=값, Bearer, JWT, 긴 무작위 문자열) · 주소의 ?뒤 값.
 * 오류를 찾는 데 필요한 앱 이름·화면 이름·스택은 남긴다.
 */
object Redact {
    private val email = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")
    private val phoneKr = Regex("""(?<![\d.])(?:\+82[- ]?|0)1[016789][- .]?\d{3,4}[- .]?\d{4}(?![\d.])""")
    private val phoneIntl = Regex("""\+\d{1,3}[- ]?\d{2,4}[- ]?\d{3,4}[- ]?\d{3,4}(?!\d)""")
    private val jwt = Regex("""eyJ[A-Za-z0-9_\-]{8,}\.[A-Za-z0-9_\-]{8,}\.[A-Za-z0-9_\-]{4,}""")
    private val bearer = Regex("""(?i)\b(bearer|basic)\s+[A-Za-z0-9._~+/=\-]{8,}""")
    private val keyValue = Regex(
        """(?i)\b((?:access|refresh|id|auth|session|device|push|fcm|registration)?[_\-]?(?:token|password|passwd|pwd|secret|cookie|sessionid|session|api[_\-]?key|authorization|auth|sid|otp|pin))(["']?\s*[:=]\s*["']?)([^\s"'&,;}\]]{4,})"""
    )
    private val urlQuery = Regex("""(https?://[^\s?#"']+)\?[^\s"']+""")
    /** 토큰처럼 보이는 긴 문자열 (점 바로 뒤는 패키지·클래스 이름이라 제외) */
    private val opaque = Regex("""(?<![A-Za-z0-9_\-:.])(?=[A-Za-z0-9_\-:]*\d)(?=[A-Za-z0-9_\-:]*[A-Za-z])[A-Za-z0-9_\-:]{40,}""")

    fun line(s: String): String {
        if (s.isEmpty()) return s
        var r = s
        r = jwt.replace(r, "<jwt>")
        r = urlQuery.replace(r) { "${it.groupValues[1]}?<query>" }
        r = email.replace(r, "<email>")
        r = bearer.replace(r) { "${it.groupValues[1]} <token>" }
        r = keyValue.replace(r) { "${it.groupValues[1]}${it.groupValues[2]}<hidden>" }
        r = phoneKr.replace(r, "<phone>")
        r = phoneIntl.replace(r, "<phone>")
        r = opaque.replace(r, "<token>")
        return r
    }

    fun text(s: String): String = s.lineSequence().joinToString("\n") { line(it) }
}
