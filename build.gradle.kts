plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt.android) apply false
}

// Keep build intermediates on native APFS temp storage when workspace sits on an exFAT external volume
// to avoid macOS AppleDouble (._*) files breaking AGP resource packaging.
subprojects {
    layout.buildDirectory.set(file("${System.getProperty("user.home")}/.cache/finsche-build/${project.name}"))
}

