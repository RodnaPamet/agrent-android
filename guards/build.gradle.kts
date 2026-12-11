// :guards holds the house rules as code: every rule is a registered Guard with a scanner, a
// population floor, an allowlist and controls that GuardRegistryTest proves (P0.2b). It is a
// plain Kotlin/JVM module that nothing depends on, so no rule can reach the app.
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
    // The guards read the whole repository, not this module's inputs, so Gradle cannot know
    // when a result is stale: a new file anywhere in the tree may be a violation. Declaring the
    // tree as an input would hash every file on every build; never caching costs ~2 s.
    systemProperty("agrent.repoRoot", rootProject.projectDir.absolutePath)
    outputs.upToDateWhen { false }
}

// Rewrites the guards table in CLAUDE.md from Guards.all, so the documentation cannot drift
// from the registry. GuardRegistryTest fails when the committed table differs.
tasks.register<JavaExec>("guardsTable") {
    group = "documentation"
    description = "Writes the CLAUDE.md guards table from the Guards.all registry."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("bg.agrent.guards.GuardsTableKt")
    args(rootProject.projectDir.absolutePath)
}
