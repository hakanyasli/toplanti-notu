import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.hakan.toplantinotu"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hakan.toplantinotu"
        minSdk = 30
        targetSdk = 34
        versionCode = 6
        versionName = "2.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation("androidx.browser:browser:1.8.0")
}
