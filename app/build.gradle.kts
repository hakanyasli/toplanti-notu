import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Anahtarlar önce ortam değişkeninden, yoksa .env dosyasından okunur. Koda yazılmaz.
fun secret(name: String): String {
    System.getenv(name)?.takeIf { it.isNotBlank() }?.let { return it.trim() }
    val env = File("/Users/hybookpro16/Documents/Projects/.env")
    if (env.exists()) {
        env.readLines().forEach { raw ->
            val line = raw.trim().removePrefix("export ").trim()
            if (line.startsWith("$name=")) return line.substringAfter("=").trim().trim('"', '\'')
        }
    }
    throw GradleException("$name bulunamadı (ortam değişkeni ya da .env)")
}

android {
    namespace = "com.hakan.toplantinotu"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hakan.toplantinotu"
        minSdk = 30
        targetSdk = 34
        versionCode = 3
        versionName = "1.2"
        buildConfigField("String", "DEEPGRAM_API_KEY", "\"${secret("DEEPGRAM_API_KEY")}\"")
        buildConfigField("String", "ANTHROPIC_API_KEY", "\"${secret("ANTHROPIC_API_KEY")}\"")
        buildConfigField("String", "MY_EMAIL", "\"hakan.yasli@gmail.com\"")
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}
