plugins {
    alias(libs.plugins.android.application)
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"  // или 2.0.20 / твоя версия Kotlin
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.21"
}

android {
    namespace = "com.example.tt"

    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.tt"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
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
}

dependencies {
    // ──────────────────────────────────────────────────────────────
    // 1. Compose BOM — обязательно в начале
    // ──────────────────────────────────────────────────────────────
    val composeBom = platform("androidx.compose:compose-bom:2026.02.01")
    implementation(composeBom)

    // ──────────────────────────────────────────────────────────────
    // 2. Compose библиотеки — без версий (управляются BOM)
    // ──────────────────────────────────────────────────────────────
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")

    // ──────────────────────────────────────────────────────────────
    // 3. activity-compose — ЯВНО указываем версию (самый надёжный способ в 2026)
    // Последняя стабильная на февраль-март 2026 — 1.9.2 / 1.10.0-alpha*
    // ──────────────────────────────────────────────────────────────
    implementation("androidx.activity:activity-compose:1.9.2")  // или 1.10.0-alpha01, если хочешь альфу

    // ──────────────────────────────────────────────────────────────
    // 4. Твои остальные зависимости
    // ──────────────────────────────────────────────────────────────
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
    implementation("com.google.android.material:material:1.12.0")
    // ──────────────────────────────────────────────────────────────
    // Debug tooling (должны быть debugImplementation)
    // ──────────────────────────────────────────────────────────────
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Тесты — оставляем как есть
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}