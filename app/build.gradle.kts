plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.fridgeguard.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.fridgeguard.app"
        minSdk = 26
        targetSdk = 34
        // GitHub Actions 빌드 번호로 버전이 자동으로 올라가요 → 기존 앱 위에 덮어 설치(데이터 유지)
        val runNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionCode = runNumber
        versionName = "1.$runNumber"
    }

    // 고정된 서명 키: 새 버전을 설치할 때 앱을 지우지 않고 덮어쓸 수 있어요.
    signingConfigs {
        create("fixed") {
            storeFile = file("fridgeguard.keystore")
            storePassword = "fridgeguard"
            keyAlias = "fridgeguard"
            keyPassword = "fridgeguard"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("fixed")
        }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("fixed")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
}
