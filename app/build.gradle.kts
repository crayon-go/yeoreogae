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
        versionCode = 13
        versionName = "1.3.3"
        ndk { abiFilters += "arm64-v8a" }

        buildConfigField("String", "SUPPORT_EMAIL", "\"mintchoco.biz@gmail.com\"")
    }

    // personal: 개인 설치용(결제 없음, 모든 기능), play: Google Play 출시용(공간 1개 무료 + 영구 이용권)
    flavorDimensions += "dist"
    productFlavors {
        create("personal") {
            dimension = "dist"
            applicationId = "kr.yeoreogae.app"
            buildConfigField("boolean", "PERSONAL_BUILD", "true")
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
    kotlinOptions { jvmTarget = "17" }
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

// Play 에 올릴 번들(bundlePlayRelease)은 반드시 업로드 키로 서명돼야 한다
tasks.matching { it.name == "bundlePlayRelease" }.configureEach {
    doFirst {
        if (playKeyProps.getProperty("storeFile") == null) {
            throw GradleException("업로드 키가 없어요. key.properties 를 만들어 주세요 (key.properties.example 참고).")
        }
    }
}

dependencies {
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
    implementation("com.android.billingclient:billing:9.1.0")
    debugImplementation(libs.androidx.compose.ui.tooling)
}
