plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.nireliburu"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nireliburu"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                test.useJUnitPlatform()
                test.jvmArgs(
                    "--add-opens=java.base/java.lang=ALL-UNNAMED",
                    "--add-opens=java.base/java.util=ALL-UNNAMED",
                    "--add-opens=java.base/java.io=ALL-UNNAMED",
                    "--add-opens=java.base/java.net=ALL-UNNAMED",
                    "--add-opens=java.base/java.security=ALL-UNNAMED",
                    "--add-opens=java.base/java.text=ALL-UNNAMED",
                    "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED",
                    "--add-opens=java.desktop/java.awt.font=ALL-UNNAMED",
                    "--add-opens=jdk.compiler/com.sun.tools.javac.api=ALL-UNNAMED",
                )
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

// Room schema export: the generated JSON for schema v1 lands in
// app/schemas so later versions get a reviewed migration history
// (NireLiburuDatabase KDoc; roadmap T1.2).
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // Compose + Material 3 (ADR-005)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    debugImplementation(libs.compose.ui.tooling)

    // Core / lifecycle
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // navigation-compose / lifecycle-runtime-compose: Phase 3, when the
    // first screens land (unused in T0 — the dependency set follows ADR-005)

    // Hilt (ADR-005)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    // WorkManager worker injection (androidx.hilt:hilt-work + its KSP compiler)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    // Room (ADR-005)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Background work (ADR-005)
    implementation(libs.androidx.work.runtime.ktx)

    // Credential Manager (ADR-005)
    implementation(libs.androidx.credentials)
    // Play-services backend (framework-native only from API 34; needed on
    // API 26..33 — lint: CredentialDependency)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    // Images — FB2 covers (ADR-005: Coil)
    implementation(libs.coil.compose)

    // Kotlin ecosystem (ADR-005)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    // Instrumented tests (androidTest; roadmap T1.2 AC: instrumented Room
    // tests on an emulator — core for ApplicationProvider, ext.junit for
    // AndroidJUnit4, runner for the configured AndroidJUnitRunner)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)

    // Tests (ADR-005: JUnit 5 + MockK + Turbine + Robolectric)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.junit.vintage.engine)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testRuntimeOnly(libs.junit.platform.launcher)
}
