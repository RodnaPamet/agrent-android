// Plugins are declared here with `apply false` and applied in each module. Declaring the
// Kotlin JVM plugin at the root also pins the Kotlin Gradle plugin version for :app, whose
// Kotlin compilation is built into AGP 9 (no separate kotlin-android plugin).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.detekt) apply false
}

// detekt on every Kotlin module: the default rules plus config/detekt/detekt.yml, no baseline, and any finding
// fails the build. 1.23.8 is the latest STABLE detekt; it is built on Kotlin 2.0 but parses this Kotlin 2.5 code
// (it runs without type resolution). detekt 2.0, which targets newer Kotlin, is still alpha.
subprojects {
    apply(plugin = "io.gitlab.arturbosch.detekt")
    extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
        buildUponDefaultConfig = true
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
        // The defaults stop at main and test; the instrumented tests (P0.2c) are code a person wrote too.
        source.setFrom(files("src/main/kotlin", "src/test/kotlin", "src/androidTest/kotlin").filter { it.exists() })
    }
}
