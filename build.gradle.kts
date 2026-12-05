// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    // Android Framework
    alias(libs.plugins.android.application) apply false

    // Kotlin Core & Compiler Plugins
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false

    // Code Generation & Dependency Injection
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}

/**
 * Root clean task to clear all build directory artifacts.
 * Usage: ./gradlew clean
 */
tasks.register<Delete>("clean") {
    group = "build"
    description = "Deletes the root build directory."
    delete(rootProject.layout.buildDirectory)
}