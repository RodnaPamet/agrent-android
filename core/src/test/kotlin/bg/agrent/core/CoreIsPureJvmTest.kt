package bg.agrent.core

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * :core must stay a plain JVM module: no Android plugin, no AndroidX or Google Android
 * dependency, and no source importing `android.` or `androidx.`. That is what lets its
 * tests run without Robolectric and lets a future non-Android consumer use it.
 *
 * The detector is proved against two fixtures that violate the rule, so a detector that
 * stopped matching cannot pass over a clean tree by accident.
 */
class CoreIsPureJvmTest {
    private val moduleDir = File(".").canonicalFile

    @Test
    fun theRealModuleIsPure() {
        val buildScript = File(moduleDir, "build.gradle.kts")
        assertTrue(buildScript.isFile, "expected to run from the :core module directory, was $moduleDir")
        val sources = File(moduleDir, "src/main").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue(sources.isNotEmpty(), "found no :core sources; the scan would pass over nothing")

        val violations = PurityScan.buildScript(buildScript.readText()) +
            sources.flatMap { PurityScan.source(it.name, it.readText()) }
        assertEquals(emptyList<String>(), violations)
    }

    @Test
    fun anAndroidPluginIsReported() {
        val fixture = fixture("android-plugin.gradle.kts.txt")
        assertTrue(PurityScan.buildScript(fixture).isNotEmpty(), "the android-plugin fixture was not reported")
    }

    @Test
    fun anAndroidImportIsReported() {
        val fixture = fixture("android-import.kt.txt")
        val reported = PurityScan.source("android-import.kt", fixture)
        assertTrue(reported.isNotEmpty(), "the android-import fixture was not reported")
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/purity/$name")) { "missing fixture $name" }.readText()
}

internal object PurityScan {
    private val androidPlugin = Regex("""com\.android\.|libs\.plugins\.android""")
    private val androidDependency = Regex(""""(androidx\.|com\.google\.android\.)|libs\.androidx""")
    private val androidImport = Regex("""^\s*import\s+(android|androidx)\.""", RegexOption.MULTILINE)

    fun buildScript(text: String): List<String> {
        val code = text.lines().filterNot { it.trimStart().startsWith("//") }.joinToString("\n")
        return buildList {
            if (androidPlugin.containsMatchIn(code)) add("build script applies an Android plugin")
            if (androidDependency.containsMatchIn(code)) {
                add("build script declares an AndroidX or Google Android dependency")
            }
        }
    }

    fun source(name: String, text: String): List<String> =
        androidImport.findAll(text).map { "$name: ${it.value.trim()}" }.toList()
}
