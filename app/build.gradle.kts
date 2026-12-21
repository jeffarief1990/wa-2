plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// ====== UBAH VERSI DI SINI SAJA ======
val appVersion = "1.1"   // tampil di nama app, nama APK, dan layar aplikasi
val appVersionCode = 2   // naikkan 1 setiap revisi (2, 3, ...)
// =====================================

base {
    archivesName.set("WaCallShortcut-v$appVersion")
}

android {
    namespace = "com.example.wacall"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.wacall"
        minSdk = 26
        targetSdk = 30
        versionCode = appVersionCode
        versionName = appVersion
        resValue("string", "app_name", "WA Call Shortcut v$appVersion")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
