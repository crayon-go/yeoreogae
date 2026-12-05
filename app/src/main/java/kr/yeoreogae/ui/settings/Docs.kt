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
    const val DEVELOPER = "여러개"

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

        제7조 (유료 이용권)
        유료 이용권을 판매하는 경우 결제·환불 조건은 구매 화면과 Google Play 정책에 따릅니다.
    """.trimIndent()

    private val PRIVACY = """
        '여러개'는 이용자의 개인정보를 수집하지 않습니다.

        1. 수집하는 정보
        회원가입, 광고, 이용 통계 기능이 없으며, 앱을 이용하는 동안 어떤 개인정보도 외부 서버로 보내지 않습니다.

        2. 기기 안에 저장되는 정보
        • 공간 목록(공간 이름, 아이콘, 원본 앱 패키지 이름)
        • 각 공간 안에서 실행된 앱이 만든 데이터(로그인 정보 등)
        이 정보는 이 기기 안의 앱 전용 보호 저장소에만 저장되며, 공간을 삭제하거나 앱을 지우면 함께 삭제됩니다.

        3. 오류 기록
        '오류 기록 보내기'를 누르면 최근 실행 기록이 담긴 파일이 만들어지고, 이용자가 고른 앱(메일 등)으로만 공유됩니다. 이용자가 직접 보내지 않으면 기기 밖으로 나가지 않습니다.

        4. 권한
        • 설치된 앱 목록 조회: 공간에 넣을 앱을 보여 주기 위해 사용합니다.
        • 카메라·위치·저장소 등: 공간 안의 앱이 요청할 때 여러개 이름으로 허용 창이 뜹니다. 여러개 자체는 이 권한으로 정보를 모으지 않습니다.
        • 알림: 공간 안 앱의 알림을 보여 주기 위해 사용합니다.

        5. 공간 안의 앱
        공간에서 실행되는 각 앱은 자체 개인정보처리방침에 따라 정보를 처리합니다.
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

        ■ toml4j — Copyright Moandji Ezana
        MIT License

        Apache License 2.0 전문: https://www.apache.org/licenses/LICENSE-2.0
        MIT License 전문: https://opensource.org/license/mit
    """.trimIndent()
}
