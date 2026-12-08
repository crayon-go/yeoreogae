package kr.yeoreogae.ui.common

/** 받침에 맞춰 조사를 붙인다. 예) "피클 1".josa("을", "를") → "피클 1을" */
fun String.josa(withBatchim: String, withoutBatchim: String): String {
    val c = trimEnd().lastOrNull() ?: return this + withoutBatchim
    val has: Boolean? = when {
        c in '가'..'힣' -> (c - '가') % 28 != 0
        c.isDigit() -> c in "013678"
        else -> null
    }
    return this + when (has) {
        true -> withBatchim
        false -> withoutBatchim
        null -> "$withBatchim($withoutBatchim)"
    }
}

/** 지금 앱 언어가 한국어일 때만 조사를 붙인다 (영어 문구에는 이름만 넣는다) */
fun String.josaKo(withBatchim: String, withoutBatchim: String): String =
    if (java.util.Locale.getDefault().language == "ko") josa(withBatchim, withoutBatchim) else this
