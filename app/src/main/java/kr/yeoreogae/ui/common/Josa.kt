package kr.yeoreogae.ui.common

/** 받침에 맞춰 조사를 붙인다. 예) "피클 1".josa("을", "를") → "피클 1을" */
fun String.josa(withBatchim: String, withoutBatchim: String): String {
    val has = hasBatchim(trimEnd()) ?: return this + "$withBatchim($withoutBatchim)"
    return this + if (has) withBatchim else withoutBatchim
}

/**
 * 마지막 글자를 우리말로 읽었을 때 받침이 있는지. 모르면 null.
 * 영어 이름은 흔한 읽기로 어림한다: KakaoTalk→톡(O), Chat→챗(O), Web→웹(O), Instagram→램(O), Google→글(O),
 * Line→인(O), Chrome→롬(O), Link→크(X), Drive→브(X), Messenger→저(X), Notes→스(X)
 */
internal fun hasBatchim(s: String): Boolean? {
    val c = s.lastOrNull() ?: return null
    return when {
        c in '가'..'힣' -> (c - '가') % 28 != 0
        c.isDigit() -> c in "013678"
        c in 'a'..'z' || c in 'A'..'Z' -> englishBatchim(s.takeLastWhile { it.isLetter() }.lowercase())
        else -> null
    }
}

private fun englishBatchim(w: String): Boolean {
    if (w.isEmpty()) return false
    val vowels = "aeiou"
    val last = w.last()
    val prev = w.getOrNull(w.length - 2)
    // 겹자음(App·Matt)은 그 앞 글자로 본다: App → 앱
    val before = if (prev == last) w.getOrNull(w.length - 3) else prev
    val afterVowel = before != null && before in vowels
    // 대문자 약어 한 글자(X, Y 등)나 짧은 약어는 글자 이름으로 읽혀 대부분 받침이 없다 (엑스, 와이)
    if (w.length == 1) return last in "lmn"  // 엘, 엠, 엔
    return when (last) {
        'l', 'm', 'n' -> true
        'g' -> prev == 'n'                       // -ng: 링, 킹
        'k' -> afterVowel || prev == 'c' || w.endsWith("talk")  // 북·블랙·톡(Talk) / 링크
        'p', 't', 'b', 'c' -> afterVowel         // 앱·챗·웹·뮤직 / 캠프·페인트
        'e' -> prev != null && prev in "lmn"     // 구글·라인·크롬 / 드라이브
        else -> false
    }
}

/** 지금 앱 언어가 한국어일 때만 조사를 붙인다 (영어 문구에는 이름만 넣는다) */
fun String.josaKo(withBatchim: String, withoutBatchim: String): String =
    if (java.util.Locale.getDefault().language == "ko") josa(withBatchim, withoutBatchim) else this
