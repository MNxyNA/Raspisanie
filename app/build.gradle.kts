plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.raspisanie"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.raspisanie"
        minSdk = 24
        targetSdk = 34
        versionCode = 20
        versionName = "1.10.1"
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
