plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val rootExt = rootProject.extra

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
        versionCode = 8
        versionName = "1.1.3"
        ndk { abiFilters += "arm64-v8a" }

        // 개인용 빌드: 결제 없이 모든 기능 사용. 나중에 배포용 빌드에서 false로.
        buildConfigField("boolean", "PERSONAL_BUILD", "true")
        buildConfigField("String", "SUPPORT_EMAIL", "\"\"")
    }

    signingConfigs {
        // 개인 설치용. 같은 키로 계속 서명해야 업데이트 설치 시 데이터가 유지됨.
        create("personal") {
            storeFile = rootProject.file("keystore/yeoreogae.jks")
            storePassword = "yeoreogae"
            keyAlias = "yeoreogae"
            keyPassword = "yeoreogae"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("personal")
        }
        release {
            signingConfig = signingConfigs.getByName("personal")
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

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
    debugImplementation(libs.androidx.compose.ui.tooling)
}
