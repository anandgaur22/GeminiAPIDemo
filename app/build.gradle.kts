import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// ── Read the Gemini API key from local.properties ─────────────────────────────
// local.properties is NOT checked into git (see .gitignore), so the key never
// leaves your machine. We read it here at build time and expose it to Kotlin
// through BuildConfig below. If the key is missing we fall back to an empty
// string and let the app show a friendly "add your key" message at runtime.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val geminiApiKey: String = localProperties.getProperty("GEMINI_API_KEY") ?: ""

android {
    namespace = "com.anandgaur.geminiapidemo"
    // compileSdk 37: the AndroidX libraries we depend on (core 1.19.0,
    // lifecycle 2.11.0) require compiling against API 37 or later.
    compileSdk = 37

    defaultConfig {
        applicationId = "com.anandgaur.geminiapidemo"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Expose the key to Kotlin as BuildConfig.GEMINI_API_KEY.
        // We wrap it in quotes because buildConfigField writes the value into
        // generated Java source verbatim.
        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true   // needed so BuildConfig.GEMINI_API_KEY is generated
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // ── Gemini demo dependencies ──────────────────────────────────────────────
    implementation(libs.generativeai)                       // Google AI Gemini SDK
    implementation(libs.kotlinx.coroutines.android)         // coroutines for streaming
    implementation(libs.androidx.lifecycle.viewmodel.compose) // viewModel() in Compose

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}