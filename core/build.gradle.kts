// :core is pure Kotlin/JVM: no Android plugin and no AndroidX, so its logic (versions,
// and later the wire types, geometry, BgDate and UserMessage) runs on a plain JVM in
// milliseconds. CoreIsPureJvmTest holds that.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
