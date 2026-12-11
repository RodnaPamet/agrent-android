package bg.agrent.guards

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Break that proves it can fail: stop reading `include(…)` and every module reads as excluded. */
class ModuleWiringGuardTest {

    private fun tree(settings: String, tasks: String, build: String = "dependencies { testImplementation(x) }\n") =
        GuardTesting.tree(
            mapOf(
                "settings.gradle.kts" to settings,
                "app/build.gradle.kts" to "plugins { alias(libs.plugins.android.application) }\n$build",
                "app/src/test/kotlin/A.kt" to "class A",
                "core/build.gradle.kts" to "plugins { alias(libs.plugins.kotlin.jvm) }\n$build",
                "core/src/test/kotlin/B.kt" to "class B",
                "scripts/check.sh" to "GRADLE_TASKS=($tasks)\n",
                ".github/workflows/ci.yml" to "jobs:\n  t:\n    steps:\n      - run: scripts/check.sh\n",
            ),
        )

    @Test
    fun theRealModulesAreWired() {
        assertTrue(ModuleWiringGuard.findings(GuardTesting.repo).isEmpty())
        assertTrue(ModuleWiringGuard.population(GuardTesting.repo) >= ModuleWiringGuard.floor)
    }

    @Test
    fun aModuleMissingFromSettingsIsReported() {
        val found = ModuleWiringGuard.findings(tree("include(\":app\")", "testDebugUnitTest :core:test"))
        assertEquals(1, found.size, GuardTesting.describe(found))
        assertTrue(found.single().message.contains(":core"))
    }

    @Test
    fun aJvmModuleNeedsItsOwnTestTask() {
        val found = ModuleWiringGuard.findings(tree("include(\":app\", \":core\")", "testDebugUnitTest"))
        assertTrue(found.any { it.message.contains(":core:test") }, GuardTesting.describe(found))
    }

    @Test
    fun aModuleWithTestsNeedsATestDependency() {
        val found = ModuleWiringGuard.findings(tree("include(\":app\", \":core\")", "testDebugUnitTest :core:test", ""))
        assertEquals(2, found.count { it.message.contains("no test dependency") }, GuardTesting.describe(found))
    }
}
