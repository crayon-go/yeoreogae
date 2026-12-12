import java.util.Properties
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val rootExt = rootProject.extra

// Play 업로드 키: git 에 올리지 않는 key.properties 에 둔다 (형식은 key.properties.example)
val playKeyProps = Properties().apply {
    val f = rootProject.file("key.properties")
    if (f.isFile) f.inputStream().use { load(it) }
}

android {
    namespace = "kr.yeoreogae"
    compileSdk = rootExt["compileSdkVersion"] as Int
    buildToolsVersion = "36.0.0"
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "kr.yeoreogae.app"
        minSdk = rootExt["minSdk"] as Int
        @Suppress("ExpiredTargetSdkVersion")
        targetSdk = rootExt["targetSdkVersion"] as Int
        versionCode = 20
        versionName = "1.4.6"
        ndk { abiFilters += "arm64-v8a" }

        buildConfigField("String", "SUPPORT_EMAIL", "\"mintchoco.biz@gmail.com\"")

        // AdMob: 기본은 Google 공식 테스트 ID. 실제 ID는 play 플래버의 release 빌드에만 넣는다
        // (내 앱의 실제 광고를 직접 보거나 누르면 무효 트래픽으로 계정이 정지될 수 있다)
        manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
        buildConfigField("String", "AD_INTERSTITIAL", "\"ca-app-pub-3940256099942544/1033173712\"")
        buildConfigField("String", "AD_APP_OPEN", "\"ca-app-pub-3940256099942544/9257395921\"")
        buildConfigField("String", "AD_BANNER_HOME", "\"ca-app-pub-3940256099942544/9214589741\"")
        buildConfigField("String", "AD_BANNER_SETTINGS", "\"ca-app-pub-3940256099942544/9214589741\"")
        buildConfigField("String", "AD_BANNER_ADD", "\"ca-app-pub-3940256099942544/9214589741\"")
        buildConfigField("String", "AD_BANNER_HELP", "\"ca-app-pub-3940256099942544/9214589741\"")
        buildConfigField("String", "AD_REWARDED", "\"ca-app-pub-3940256099942544/5224354917\"")
    }

    // personal: 개인 설치용(광고 없음), play: Google Play 출시용(공간을 열 때 광고).
    // 예전 영구 이용권(Play 결제) 버전은 git 태그 billing-lifetime-1.3.3 에 있다.
    flavorDimensions += "dist"
    productFlavors {
        create("personal") {
            dimension = "dist"
            applicationId = "kr.yeoreogae.app"
            buildConfigField("boolean", "PERSONAL_BUILD", "true")
            // 폰 시험판 번호: tools/phone/personal_apk.sh 가 -PtestBuild=N 으로 넘긴다 → 버전 '1.4.5-N'
            // (설정의 버전 줄·오류 기록 첫 줄에 보임. 번호 ↔ 커밋은 tools/phone/TEST_BUILDS.md)
            (project.findProperty("testBuild") as String?)?.let { versionNameSuffix = "-$it" }
        }
        create("play") {
            dimension = "dist"
            // Play 패키지 이름 (한 번 올리면 바꿀 수 없음)
            applicationId = "com.mintchoco.yeoreogae"
            buildConfigField("boolean", "PERSONAL_BUILD", "false")
        }
    }

    signingConfigs {
        // 개인 설치용. 같은 키로 계속 서명해야 업데이트 설치 시 데이터가 유지됨.
        create("personal") {
            storeFile = rootProject.file("keystore/yeoreogae.jks")
            storePassword = "yeoreogae"
            keyAlias = "yeoreogae"
            keyPassword = "yeoreogae"
        }
        if (playKeyProps.getProperty("storeFile") != null) {
            create("play") {
                storeFile = rootProject.file(playKeyProps.getProperty("storeFile"))
                storePassword = playKeyProps.getProperty("storePassword")
                keyAlias = playKeyProps.getProperty("keyAlias")
                keyPassword = playKeyProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }


    // 서명: personal 은 개인 키, play 는 업로드 키(없으면 개발용으로 개인 키 — 업로드용 빌드는 아래에서 막음)
    productFlavors.getByName("personal").signingConfig = signingConfigs.getByName("personal")
    productFlavors.getByName("play").signingConfig =
        signingConfigs.findByName("play") ?: signingConfigs.getByName("personal")

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        jniLibs { useLegacyPackaging = true }
    }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

base.archivesName.set("yeoreogae")

// play 의 release 빌드만 실제 AdMob ID (AdMob 앱 '여러개', 2026-12-06 생성)
androidComponents {
    onVariants(selector().withFlavor("dist" to "play").withBuildType("release")) { v ->
        v.manifestPlaceholders.put("admobAppId", "ca-app-pub-7394067648690237~4800432230")
        v.buildConfigFields?.put("AD_INTERSTITIAL",
            com.android.build.api.variant.BuildConfigField("String", "\"ca-app-pub-7394067648690237/9669615531\"", "공간 열기 전면"))
        v.buildConfigFields?.put("AD_APP_OPEN",
            com.android.build.api.variant.BuildConfigField("String", "\"ca-app-pub-7394067648690237/2118428578\"", "바로가기 앱 오프닝"))
        v.buildConfigFields?.put("AD_BANNER_HOME",
            com.android.build.api.variant.BuildConfigField("String", "\"ca-app-pub-7394067648690237/1345557905\"", "홈 하단 배너"))
        v.buildConfigFields?.put("AD_BANNER_SETTINGS",
            com.android.build.api.variant.BuildConfigField("String", "\"ca-app-pub-7394067648690237/8181274041\"", "설정 하단 배너"))
        v.buildConfigFields?.put("AD_BANNER_ADD",
            com.android.build.api.variant.BuildConfigField("String", "\"ca-app-pub-7394067648690237/6746717539\"", "새 공간 하단 배너"))
        v.buildConfigFields?.put("AD_BANNER_HELP",
            com.android.build.api.variant.BuildConfigField("String", "\"ca-app-pub-7394067648690237/8045542671\"", "도움말·문서 하단 배너"))
        v.buildConfigFields?.put("AD_REWARDED",
            com.android.build.api.variant.BuildConfigField("String", "\"ca-app-pub-7394067648690237/4893920673\"", "광고 없이 30분 보상형"))
    }
}

// Play 에 올릴 번들(bundlePlayRelease)은 반드시 업로드 키로 서명돼야 한다
tasks.matching { it.name == "bundlePlayRelease" }.configureEach {
    doFirst {
        if (playKeyProps.getProperty("storeFile") == null) {
            throw GradleException("업로드 키가 없어요. key.properties 를 만들어 주세요 (key.properties.example 참고).")
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // 단위 시험에서 org.json 실제 구현 (안드로이드 것은 빈 껍데기)
    testImplementation("org.json:json:20240303")
    implementation(project(":Bcore"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // 25.1+ 는 Kotlin 2.3 으로 빌드돼 지금 Kotlin(2.1)으로는 못 읽는다. Kotlin 을 올리면 같이 올린다.
    implementation("com.google.android.gms:play-services-ads:25.5.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")
    // Play 앱 평가 창 (D2)
    implementation("com.google.android.play:review-ktx:2.0.2")
    debugImplementation(libs.androidx.compose.ui.tooling)
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}
