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

// THROWAWAY (P0.2a gate proof): :core collects zero tests while Gradle stays green, so only the
// test-count gate can fail the job. Reverted next commit.
tasks.test {
    filter {
        excludeTestsMatching("*")
        isFailOnNoMatchingTests = false
    }
}
