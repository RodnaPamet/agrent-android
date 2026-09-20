plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "bg.agrent"
    compileSdk = 35

    defaultConfig {
        applicationId = "bg.agrent"
        // 26: Keystore + java.time without desugaring. Custom Tabs are older.
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        // The redirect scheme lives in ONE place and is injected into both the
        // manifest and Config.kt. Three things must agree or sign-in fails with
        // `redirect_uri_not_allowed`: this value, the intent-filter below, and
        // the server's NATIVE_AUTH_REDIRECT_ALLOWLIST.
        manifestPlaceholders["authScheme"] = "bg.agrent.android"
        buildConfigField("String", "AUTH_SCHEME", "\"bg.agrent.android\"")
        buildConfigField("String", "BASE_URL", "\"https://app.agrent.bg\"")
    }

    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // Custom Tabs — NOT a WebView. A WebView has no shared system cookie jar,
    // cannot reuse an existing browser session, and is refused by Google's
    // OAuth guidance. This is the counterpart to iOS ASWebAuthenticationSession.
    implementation("androidx.browser:browser:1.8.0")

    // Keystore-backed storage for the refresh token — counterpart to Keychain.
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    testImplementation("junit:junit:4.13.2")
}
