// Root build script.
//
// AGP 9 has built-in Kotlin support: the org.jetbrains.kotlin.android plugin
// must NOT be applied (see AGP 9.0 release notes, "Built-in Kotlin").
// To use a KGP/KSP version newer than AGP's baseline (KGP 2.2.10 /
// KSP 2.2.10-2.0.2), the release notes prescribe adding their classpaths to
// the root buildscript. Versions are kept in sync with gradle/libs.versions.toml
// (kotlin = 2.4.20, ksp = 2.3.12).
buildscript {
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.20")
        classpath("com.google.devtools.ksp:symbol-processing-gradle-plugin:2.3.12")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}
