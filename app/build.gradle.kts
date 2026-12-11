plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.eisenhower.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.eisenhower.app.v3"
        minSdk = 21
        targetSdk = 35
        versionCode = 20
        versionName = "3.0"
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
}
