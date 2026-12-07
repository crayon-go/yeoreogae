package kr.yeoreogae.ui.settings

enum class Doc(val title: String) {
    Terms("이용약관"),
    Privacy("개인정보처리방침"),
    OpenSource("오픈소스 라이선스"),
}

/**
 * 약관 문서 초안. 유료로 배포하기 전에는 실제 운영 주체·연락처를 넣고 전문가 검토를 받아야 한다.
 */
object Docs {
    const val DEVELOPER = "민트초코맛꼬깔콘"
    const val EMAIL = "mintchoco.biz@gmail.com"

    fun text(doc: Doc): String = when (doc) {
        Doc.Terms -> TERMS
        Doc.Privacy -> PRIVACY
        Doc.OpenSource -> OPEN_SOURCE
    }

    private val TERMS = """
        제1조 (목적)
        이 약관은 '여러개'(이하 "앱")를 이용하는 데 필요한 조건과 절차를 정합니다.

        제2조 (서비스 내용)
        앱은 이용자의 기기에 이미 설치된 앱을 '공간'에서 따로 실행할 수 있게 해 주는 도구입니다. 앱은 다른 앱을 내려받거나 설치하지 않습니다.

        제3조 (이용자의 의무)
        1. 이용자는 공간에서 실행하는 각 앱의 이용약관과 관련 법령을 직접 지켜야 합니다.
        2. 이용자는 타인의 계정을 무단으로 사용하거나 각 앱 운영자가 금지한 방식으로 앱을 이용해서는 안 됩니다.
        3. 이용자는 믿을 수 있는 앱만 공간에 넣어야 합니다. 모든 공간은 이 앱 안에서 함께 실행됩니다.

        제4조 (제한 사항)
        1. 일부 앱이나 기능(다른 앱을 거치는 로그인, 파일 공유, 결제 등)은 공간에서 정상적으로 작동하지 않을 수 있습니다.
        2. 보안 환경을 요구하는 앱(금융·인증 앱 등)은 공간에서 실행되지 않을 수 있습니다.

        제5조 (데이터)
        공간의 데이터는 이 기기 안의 보호된 저장소에만 보관되며, 공간을 삭제하거나 앱을 지우면 함께 삭제됩니다. 데이터 백업은 제공하지 않습니다.

        제6조 (책임의 한계)
        앱은 공간에서 실행되는 다른 앱의 동작, 계정 제재, 데이터 손실에 대해 고의 또는 중대한 과실이 없는 한 책임을 지지 않습니다. 공간에서 쓰는 앱과 그 상표는 각 운영자의 것이며, 앱은 해당 운영자와 제휴 관계가 없습니다.

        제7조 (광고)
        1. 앱은 무료이며, Google Play 에서 받은 앱은 공간을 열 때 Google AdMob 광고가 한 번 나옵니다. 광고를 닫으면 공간이 열립니다. 홈·설정·새 공간 만들기·도움말 화면 아래에는 배너 광고가 나옵니다.
        2. 이용자가 원하면 보상형 광고를 끝까지 보고 10분 동안 공간을 열 때 광고 없이 이용할 수 있습니다. 배너 광고는 그대로 나옵니다. 이 혜택은 그 기기에서만 적용되고 다른 것으로 바꾸거나 돌려받을 수 없습니다.
        3. 광고를 받지 못하면 광고 없이 공간이 열립니다. 광고 내용과 광고를 통해 연결되는 상품·서비스는 각 광고주의 책임입니다.

        제8조 (운영자)
        운영자: $DEVELOPER
        연락처: $EMAIL

        시행일: 2026년 12월 7일
    """.trimIndent()

    private val PRIVACY = """
        '여러개'(이하 "앱")의 운영자는 이용자의 개인정보를 수집하지 않습니다. 다만 Google Play 에서 받은 앱에 포함된 광고 SDK(Google AdMob)가 아래 3조의 정보를 직접 수집합니다.

        1. 운영자가 수집하는 정보
        앱에는 회원가입과 이용 통계 기능이 없으며, 앱은 어떤 개인정보도 운영자의 서버로 보내지 않습니다. 운영자는 서버를 두지 않습니다.

        2. 기기 안에만 저장되는 정보
        • 공간 목록(공간 이름, 색, 아이콘, 원본 앱 패키지 이름, 마지막 사용 시각)
        • 각 공간 안에서 실행된 앱이 만든 데이터(로그인 정보 등)
        이 정보는 이 기기 안의 앱 전용 보호 저장소에만 저장되며, 공간을 삭제하거나 앱을 지우면 함께 삭제됩니다. 운영자는 이 정보를 볼 수 없습니다.

        3. 광고와 행태정보
        Google Play 에서 받은 앱은 공간을 열 때, 앱 화면 아래, 이용자가 고른 보상형 광고에서 Google AdMob 광고를 보여 줍니다. 앱에 포함된 AdMob 은 광고 제공·측정과 맞춤형 광고를 위해 광고 ID, IP 주소와 이를 바탕으로 추정한 대략적인 위치, 기기와 앱 정보, 광고 상호작용을 직접 수집해 Google LLC(미국)로 보냅니다. 운영자는 이 정보를 따로 받거나 저장하지 않습니다.
        자세한 내용은 Google 개인정보처리방침(https://policies.google.com/privacy)을 확인해 주세요. 기기 설정에서 광고 ID 를 재설정하거나 삭제할 수 있습니다. 유럽경제지역·영국 등 동의가 필요한 지역의 이용자에게는 맞춤 광고 동의를 따로 묻고, 설정의 '광고 개인정보 설정'에서 언제든 바꿀 수 있습니다.
        공간 안에서 실행되는 앱에는 '여러개'의 광고가 나오지 않으며, AdMob 은 공간 안 앱의 화면이나 데이터를 보지 않습니다.

        4. 오류 기록
        '오류 기록 보내기'를 누르면 최근 실행 기록이 담긴 파일이 기기 안에 만들어집니다. 이 파일은 이용자가 직접 고른 앱(메일, 메신저 등)으로 공유하거나 '휴대폰에 저장'을 눌렀을 때만 기기 밖으로 나가며, 받은 기록은 문제 해결에만 쓰고 해결 후 삭제합니다.

        5. 권한
        • 설치된 앱 보기: 공간에 넣을 앱 목록을 보여 주기 위해 실행할 수 있는 앱만 조회합니다.
        • 카메라·마이크·위치·연락처 등: 공간 안의 앱이 요청할 때 '여러개' 이름으로 허용 창이 뜹니다. 허용 여부는 이용자가 정하며, '여러개' 자체는 이 권한으로 정보를 모으지 않습니다.
        • 알림: 공간 안 앱의 알림을 보여 주기 위해 사용합니다.
        • 생체 인증: 잠근 공간을 열 때 휴대폰의 지문·얼굴 인식이나 화면 잠금으로 확인합니다. 인증은 휴대폰이 처리하며, 여러개는 확인 결과만 받고 생체 정보는 받지 않습니다.

        6. 공간 안의 앱
        공간에서 실행되는 각 앱은 그 앱의 개인정보처리방침에 따라 정보를 처리합니다.

        7. 문의
        개인정보 관련 문의: $EMAIL (운영자: $DEVELOPER)

        시행일: 2026년 12월 7일
    """.trimIndent()

    private val OPEN_SOURCE = """
        여러개는 아래 오픈소스 소프트웨어를 사용합니다.

        ■ BlackBox / NewBlackbox / BlackBox Reborn (공간 엔진)
        Copyright niunaijun, ALEX5402, fdavids77 외 기여자
        Apache License 2.0
        여러개에서 일부 수정해 사용합니다(외부 로그 전송 제거 등).

        ■ Dobby, xDL (엔진 내부 네이티브 후킹 라이브러리)
        Apache License 2.0 / MIT License

        ■ FreeReflection — Copyright weishu
        MIT License

        ■ AndroidX, Jetpack Compose, Material Components — Copyright The Android Open Source Project
        Apache License 2.0

        ■ Kotlin, kotlinx.coroutines — Copyright JetBrains s.r.o.
        Apache License 2.0

        ■ Google Mobile Ads SDK, User Messaging Platform — Copyright Google LLC
        Google 서비스 약관(https://policies.google.com/terms)과 AdMob 정책에 따라 사용합니다.

        ■ toml4j — Copyright Moandji Ezana
        MIT License

        Apache License 2.0 전문: https://www.apache.org/licenses/LICENSE-2.0
        MIT License 전문: https://opensource.org/license/mit
    """.trimIndent()
}
