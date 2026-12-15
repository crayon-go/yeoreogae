package kr.yeoreogae.ui.settings

import androidx.annotation.StringRes
import kr.yeoreogae.R

enum class Doc(@StringRes val titleRes: Int) {
    Terms(R.string.doc_terms),
    Privacy(R.string.doc_privacy),
    OpenSource(R.string.doc_open_source),
}

/**
 * 약관 문서 초안. 유료로 배포하기 전에는 실제 운영 주체·연락처를 넣고 전문가 검토를 받아야 한다.
 */
object Docs {
    const val DEVELOPER = "민트초코맛꼬깔콘"
    const val EMAIL = "mintchoco.biz@gmail.com"

    /** 한국어 기기에서는 한국어 원문, 그 밖에는 영어 번역본. 두 판이 다르면 한국어가 우선한다. */
    fun text(doc: Doc): String {
        val ko = java.util.Locale.getDefault().language == "ko"
        return when (doc) {
            Doc.Terms -> if (ko) TERMS else TERMS_EN
            Doc.Privacy -> if (ko) PRIVACY else PRIVACY_EN
            Doc.OpenSource -> if (ko) OPEN_SOURCE else OPEN_SOURCE_EN
        }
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
        공간의 데이터는 이 기기 안의 보호된 저장소에만 보관되며, 공간을 삭제하거나 앱을 지우면 함께 삭제됩니다. 공간 안 앱의 데이터(로그인 정보·대화 등) 백업과 새 기기로 옮기기는 제공하지 않습니다. 공간의 이름·색·아이콘 같은 설정은 '공간 설정 백업'으로 파일에 저장할 수 있습니다.

        제6조 (책임의 한계)
        앱은 공간에서 실행되는 다른 앱의 동작, 계정 제재, 데이터 손실에 대해 고의 또는 중대한 과실이 없는 한 책임을 지지 않습니다. 공간에서 쓰는 앱과 그 상표는 각 운영자의 것이며, 앱은 해당 운영자와 제휴 관계가 없습니다.

        제7조 (광고)
        1. 앱은 무료이며, Google Play 에서 받은 앱은 공간을 열 때 때때로 Google AdMob 전면 광고가 나옵니다. 광고를 닫으면 공간이 열립니다. 광고 횟수와 간격은 운영자가 정하며, 앱 안의 '자주 묻는 질문'에 안내합니다. 홈·설정·새 공간 만들기·도움말 화면 아래에는 배너 광고가 나옵니다.
        2. 이용자가 원하면 보상형 광고를 끝까지 보고 정해진 시간(앱 화면에 안내) 동안 공간을 열 때 광고 없이 이용할 수 있습니다. 배너 광고는 그대로 나옵니다. 이 혜택은 그 기기에서만 적용되고 다른 것으로 바꾸거나 돌려받을 수 없습니다.
        3. 광고를 받지 못하면 광고 없이 공간이 열립니다. 광고 내용과 광고를 통해 연결되는 상품·서비스는 각 광고주의 책임입니다.

        제8조 (운영자)
        운영자: $DEVELOPER
        연락처: $EMAIL

        시행일: 2026년 12월 16일
    """.trimIndent()

    private val PRIVACY = """
        '여러개'(이하 "앱")의 운영자는 이용자의 개인정보를 수집하지 않습니다. 다만 Google Play 에서 받은 앱에 포함된 광고 SDK(Google AdMob)가 아래 3조의 정보를 직접 수집합니다.

        1. 운영자가 수집하는 정보
        앱에는 회원가입과 이용 통계 기능이 없으며, 앱은 어떤 개인정보도 운영자의 서버로 보내지 않습니다. 운영자는 서버를 두지 않습니다.

        2. 기기 안에만 저장되는 정보
        • 공간 목록(공간 이름, 색, 아이콘, 원본 앱 패키지 이름, 마지막 사용 시각)
        • 각 공간 안에서 실행된 앱이 만든 데이터(로그인 정보 등)
        이 정보는 이 기기 안의 앱 전용 보호 저장소에만 저장되며, 공간을 삭제하거나 앱을 지우면 함께 삭제됩니다. 클라우드 백업과 새 기기로 옮기기에서도 빠집니다. 운영자는 이 정보를 볼 수 없습니다.
        공간끼리 로그인 정보와 앱 데이터는 따로 보관되지만, 휴대폰 입장에서는 모든 공간이 '여러개' 앱 하나입니다. 따라서 사진·다운로드 같은 공용 저장공간, 클립보드, 기기 정보는 공간끼리 그리고 원본 앱과 함께 쓰입니다.

        3. 광고와 행태정보
        Google Play 에서 받은 앱은 공간을 열 때, 앱 화면 아래, 이용자가 고른 보상형 광고에서 Google AdMob 광고를 보여 줍니다. 앱에 포함된 AdMob 은 광고 제공·측정과 맞춤형 광고를 위해 광고 ID, IP 주소와 이를 바탕으로 추정한 대략적인 위치, 기기와 앱 정보, 광고 상호작용을 직접 수집해 Google LLC(미국)로 보냅니다. 운영자는 이 정보를 따로 받거나 저장하지 않습니다.
        자세한 내용은 Google 개인정보처리방침(https://policies.google.com/privacy)을 확인해 주세요. 기기 설정에서 광고 ID 를 재설정하거나 삭제할 수 있습니다. 유럽경제지역·영국 등 동의가 필요한 지역의 이용자에게는 맞춤 광고 동의를 따로 묻고, 설정의 '광고 개인정보 설정'에서 언제든 바꿀 수 있습니다.
        공간 안에서 실행되는 앱에는 '여러개'의 광고가 나오지 않으며, AdMob 은 공간 안 앱의 화면이나 데이터를 보지 않습니다.

        4. 오류 기록
        '오류 기록 보내기'를 누르면 최근 실행 기록이 담긴 파일이 기기 안에 만들어집니다. 파일을 만들 때 이메일 주소·전화번호·로그인 토큰처럼 보이는 값은 가립니다. 이 파일은 이용자가 직접 고른 앱(메일, 메신저 등)으로 공유하거나 '휴대폰에 저장'을 눌렀을 때만 기기 밖으로 나가며, 받은 기록은 문제 해결에만 쓰고 해결 후 삭제합니다.

        5. 권한
        • 설치된 앱 보기: 공간에 넣을 앱 목록을 보여 주기 위해 실행할 수 있는 앱만 조회합니다.
        • 카메라·마이크·위치·연락처 등: 공간 안의 앱이 요청할 때 '여러개' 이름으로 허용 창이 뜹니다. 허용 여부는 이용자가 정하며, '여러개' 자체는 이 권한으로 정보를 모으지 않습니다.
        • 알림: 공간 안 앱의 알림을 보여 주기 위해 사용합니다. 잠근 공간의 알림은 잠금 화면에서 내용 없이 보입니다.
        • 푸시 알림 받기: 공간 안 앱의 푸시 알림은 Google 의 Firebase 클라우드 메시징을 거쳐 '여러개' 앞으로 오며, '여러개'는 이를 기기 안에서 해당 공간의 앱에 바로 넘깁니다. 알림 내용은 기록하거나 기기 밖으로 보내지 않습니다.
        • 생체 인증: 잠근 공간을 열 때 휴대폰의 지문·얼굴 인식이나 화면 잠금으로 확인합니다. 인증은 휴대폰이 처리하며, 여러개는 확인 결과만 받고 생체 정보는 받지 않습니다.

        6. 공간 안의 앱
        공간에서 실행되는 각 앱은 그 앱의 개인정보처리방침에 따라 정보를 처리합니다.

        7. 문의
        개인정보 관련 문의: $EMAIL (운영자: $DEVELOPER)

        시행일: 2026년 12월 10일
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

    // ---- 영어 번역본 (한국어 원문을 고치면 함께 고친다) ----

    private val TERMS_EN = """
        This is an English translation. If there is any difference, the Korean version prevails.

        Article 1 (Purpose)
        These Terms set out the conditions and procedures for using 'Multi Apps' (the "App").

        Article 2 (Service)
        The App is a tool that lets you run apps already installed on your device separately in "spaces". The App does not download or install other apps.

        Article 3 (User obligations)
        1. You must yourself comply with the terms of service of each app you run in a space and with applicable laws.
        2. You must not use another person's account without authorization or use an app in a way prohibited by its operator.
        3. You should only put apps you trust into a space. All spaces run together inside this App.

        Article 4 (Limitations)
        1. Some apps or features (sign-in through another app, file sharing, payments, etc.) may not work properly in a space.
        2. Apps that require a secure environment (banking and authentication apps, etc.) may not run in a space.

        Article 5 (Data)
        Space data is kept only in protected storage on this device and is deleted together with the space when you delete the space or uninstall the App. Backup and transfer to a new device of the data of apps in a space (sign-in info, chats, etc.) are not provided. Space settings such as names, colors and icons can be saved to a file with "Back up space settings".

        Article 6 (Limitation of liability)
        Except in cases of intent or gross negligence, the App is not liable for the behavior of other apps run in a space, account sanctions, or data loss. The apps used in spaces and their trademarks belong to their respective operators, and the App is not affiliated with those operators.

        Article 7 (Advertising)
        1. The App is free. In the App downloaded from Google Play, a Google AdMob full-screen ad is sometimes shown when you open a space. Closing the ad opens the space. The operator sets how often and how far apart ads appear and explains this in the in-app FAQ. Banner ads are shown at the bottom of the Home, Settings, Create new space, and Help screens.
        2. If you wish, you can watch a rewarded ad to the end and then open spaces without ads for a set period (shown in the App). Banner ads are still shown. This benefit applies only on that device and cannot be exchanged for anything else or refunded.
        3. If an ad cannot be received, the space opens without an ad. Each advertiser is responsible for the content of its ads and for the products and services reached through them.

        Article 8 (Operator)
        Operator: $DEVELOPER
        Contact: $EMAIL

        Effective date: December 16, 2026
    """.trimIndent()

    private val PRIVACY_EN = """
        This is an English translation. If there is any difference, the Korean version prevails.

        The operator of 'Multi Apps' (the "App") does not collect users' personal information. However, the advertising SDK (Google AdMob) included in the App downloaded from Google Play directly collects the information described in Section 3 below.

        1. Information collected by the operator
        The App has no account sign-up or usage statistics features, and the App does not send any personal information to the operator's servers. The operator does not operate any servers.

        2. Information stored only on the device
        • The list of spaces (space name, color, icon, package name of the original app, time last used)
        • Data created by the apps run inside each space (sign-in information, etc.)
        This information is stored only in the App's private protected storage on this device and is deleted when you delete the space or uninstall the App. It is also excluded from cloud backup and transfer to a new device. The operator cannot see this information.
        Sign-in information and app data are kept separately for each space, but to your phone every space is part of the single Multi Apps app. Shared storage such as photos and downloads, the clipboard, and device information are therefore shared between spaces and with the original app.

        3. Advertising and behavioral information
        The App downloaded from Google Play shows Google AdMob ads when you open a space, at the bottom of App screens, and in rewarded ads that you choose to watch. AdMob, which is included in the App, directly collects the advertising ID, IP address and the approximate location estimated from it, device and app information, and ad interactions for ad delivery and measurement and for personalized ads, and sends them to Google LLC (USA). The operator does not separately receive or store this information.
        For details, please see the Google Privacy Policy (https://policies.google.com/privacy). You can reset or delete your advertising ID in your device settings. Users in regions where consent is required, such as the European Economic Area and the United Kingdom, are separately asked for consent to personalized ads and can change their choice at any time under 'Ad privacy settings' in Settings.
        Multi Apps ads are not shown in apps running inside a space, and AdMob does not see the screens or data of apps inside a space.

        4. Error logs
        When you tap 'Send error log', a file containing recent run logs is created on the device. Values that look like email addresses, phone numbers or sign-in tokens are masked when the file is created. This file leaves the device only when you share it with an app you choose yourself (email, messenger, etc.) or tap 'Save to phone'. Logs received by the operator are used only to resolve the problem and are deleted once it is resolved.

        5. Permissions
        • View installed apps: Used to show the list of apps you can add to a space; only launchable apps are queried.
        • Camera, microphone, location, contacts, etc.: When an app inside a space requests these, a permission dialog appears under the name 'Multi Apps'. You decide whether to allow it, and Multi Apps itself does not collect information through these permissions.
        • Notifications: Used to show notifications from apps inside spaces. Notifications from locked spaces are shown without their content on the lock screen.
        • Receiving push notifications: Push notifications for apps inside spaces arrive addressed to Multi Apps through Google's Firebase Cloud Messaging, and Multi Apps passes them on, on the device, directly to the app in the right space. Notification content is not logged or sent off the device.
        • Biometric authentication: When you open a locked space, it is verified with your phone's fingerprint or face recognition or screen lock. Authentication is handled by the phone; Multi Apps receives only the verification result and does not receive biometric information.

        6. Apps inside spaces
        Each app run in a space processes information according to that app's own privacy policy.

        7. Contact
        Privacy inquiries: $EMAIL (Operator: $DEVELOPER)

        Effective date: December 10, 2026
    """.trimIndent()

    private val OPEN_SOURCE_EN = """
        This is an English translation. If there is any difference, the Korean version prevails.

        Multi Apps uses the following open source software.

        ■ BlackBox / NewBlackbox / BlackBox Reborn (space engine)
        Copyright niunaijun, ALEX5402, fdavids77 and other contributors
        Apache License 2.0
        Used by Multi Apps with some modifications (such as removing external log transmission).

        ■ Dobby, xDL (native hooking libraries inside the engine)
        Apache License 2.0 / MIT License

        ■ FreeReflection — Copyright weishu
        MIT License

        ■ AndroidX, Jetpack Compose, Material Components — Copyright The Android Open Source Project
        Apache License 2.0

        ■ Kotlin, kotlinx.coroutines — Copyright JetBrains s.r.o.
        Apache License 2.0

        ■ Google Mobile Ads SDK, User Messaging Platform — Copyright Google LLC
        Used under the Google Terms of Service (https://policies.google.com/terms) and the AdMob policies.

        ■ toml4j — Copyright Moandji Ezana
        MIT License

        Full text of the Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0
        Full text of the MIT License: https://opensource.org/license/mit
    """.trimIndent()
}
