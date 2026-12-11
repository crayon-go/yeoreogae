package kr.yeoreogae.data

/**
 * 공간에서 실제로 시험해 본 앱 (tools/compat/RESULTS.md, 실기기·에뮬레이터).
 * 새 공간 만들기 목록에서 '잘 돼요'를 위로, '안 열려요'는 아래로 보내고 표시한다.
 * 목록에 없는 앱은 표시하지 않는다(모름).
 */
object Compat {
    enum class Status { OK, BLOCKED }

    /** 첫 화면·로그인까지 확인. 앞쪽일수록 많이 쓰는 앱 (빈 홈의 '바로 만들기' 순서) */
    private val okOrdered = listOf(
        "com.kakao.talk", "net.daum.android.map",
        "com.instagram.android", "com.instagram.barcelona",
        "com.nhn.android.search", "jp.naver.line.android",
        "org.telegram.messenger", "com.discord", "com.twitter.android",
        "com.coupang.mobile",
        "com.whatsapp", "com.facebook.katana", "com.facebook.orca", "com.snapchat.android",
        "com.ss.android.ugc.trill",
        // 2026-12-11 에뮬레이터: 실행·최근 앱 다시 열기·강제 종료 뒤 다시 열기 모두 됨 (RESULTS.md 한국 앱)
        "com.nhn.android.band", "com.nhn.android.nmap", "com.nhn.android.webtoon", "com.kakao.taxi",
        "com.coupang.mobile.eats", "com.fineapp.yogiyo", "com.ebay.kr.gmarket", "com.elevenst",
        "net.bucketplace", "com.everytime.v2",
    )
    private val ok = okOrdered.toSet()

    /** 이 기기에 설치된, 잘 되는 앱 (많이 쓰는 순) */
    fun installedPopular(context: android.content.Context, max: Int): List<Pair<String, String>> =
        okOrdered.mapNotNull { pkg -> InstalledApps.label(context, pkg)?.let { pkg to it } }.take(max)

    /** 앱이 스스로 복제 환경을 막거나(보안 검사) 구글 계정이 꼭 필요해 꺼짐. 우회하지 않는다 */
    private val blocked = setOf(
        "com.towneers.www", "com.sampleapp", "viva.republica.toss",
        "com.google.android.youtube",
        // 크롬: 공간에서 시작하자마자 네이티브 CHECK(SIGTRAP)로 종료 (2026-12-10, 에뮬레이터)
        "com.android.chrome",
        // 무신사: 앱 보호 모듈(libAppSuit.so)이 실행 약 6초 뒤 매번 스스로 종료 (2026-12-11, 에뮬레이터)
        "com.musinsa.store",
    )

    fun of(packageName: String): Status? = when (packageName) {
        in ok -> Status.OK
        in blocked -> Status.BLOCKED
        else -> null
    }
}
