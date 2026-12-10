// Plugins are declared here with `apply false` and applied in each module. Declaring the
// Kotlin JVM plugin at the root also pins the Kotlin Gradle plugin version for :app, whose
// Kotlin compilation is built into AGP 9 (no separate kotlin-android plugin).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
