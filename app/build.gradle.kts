plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// The single sources of truth live in gradle.properties; the build reads them from there only.
fun agrentProperty(name: String): String =
    providers.gradleProperty("agrent.$name").orNull ?: error("gradle.properties is missing agrent.$name")

val authScheme = agrentProperty("authScheme")

android {
    // PERMANENT once uploaded to Play (decision 4): App Links, FCM and Sentry key on it.
    namespace = "bg.agrent.app"
    // Compiled against API 37.2 because the current stable AndroidX (Compose BOM 2026.12,
    // core 1.19) requires it. compileSdk only decides which APIs the code may reference;
    // runtime behaviour is opted into by targetSdk, which stays at Play's floor (36).
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "bg.agrent.app"
        minSdk = 29
        targetSdk = 36
        versionCode = 1 // P0.3a computes it in CI from the run number and attempt.
        versionName = agrentProperty("versionName")

        manifestPlaceholders["authScheme"] = authScheme
        buildConfigField("String", "AUTH_SCHEME", "\"$authScheme\"")
        buildConfigField("String", "BASE_URL", "\"${agrentProperty("baseUrl")}\"")
        buildConfigField("int", "PLAY_TARGET_SDK_FLOOR", agrentProperty("playTargetSdkFloor"))

        // Instrumented tests run on Firebase Test Lab only (P0.2c, .github/workflows/test-lab.yml):
        // agent sessions have no emulator.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    androidResources {
        // Bulgarian only. The owner's phones report English-language locales, so nothing
        // may depend on the device language.
        localeFilters += "bg"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
        checkDependencies = true
        // These four are time-dependent: each turns a green master red on a day with no code
        // change, when a newer release appears. Dependabot (P0.2a) and the target-SDK floor
        // check (P0.3a) do their job instead.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

// The code compiles for Java 17, but Robolectric's Android 36 sandbox refuses to start on
// anything older than Java 21, so the unit-test JVM alone runs on 21.
tasks.withType<Test>().configureEach {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
    // Some tests read source files directly (a values-en folder that localeFilters strips never
    // reaches the merged resources), so the sources are declared as inputs; otherwise Gradle
    // would call the task up-to-date and skip the very check that should go red.
    inputs.dir("src/main").withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("mainSources")
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)

    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    androidTestImplementation(libs.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
