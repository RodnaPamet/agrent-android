package bg.agrent.guards

import bg.agrent.guards.GuardTesting.cases
import bg.agrent.guards.GuardTesting.controlRepo
import bg.agrent.guards.GuardTesting.describe
import bg.agrent.guards.GuardTesting.repo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import kotlin.io.path.name
import kotlin.io.path.readText

/**
 * The meta-guard: every guard in the registry is proved to be able to fail, and nothing that looks
 * like a guard is left out of the registry.
 *
 * Several iOS guards guarded nothing (a `grep -A3` one line short, two target-type spellings
 * missed, a one-line constructor scan blind to a five-line constructor): a guard whose bad control
 * produces no finding is one of those. Breaks that prove this test can fail: delete a guard's
 * bad-control directory (its "has controls" case goes red, naming it); register a guard with
 * `armedIn = "P99.1"` (no such heading); declare an `object XGuard : …` without registering it.
 */
class GuardRegistryTest {

    @TestFactory
    fun everyGuardHasControlsThatWork(): List<DynamicTest> = Guards.all.flatMap { guard ->
        val bad = cases(guard, "bad")
        val good = cases(guard, "good")
        listOf(
            DynamicTest.dynamicTest("${guard.id}: has a bad and a good control") {
                assertTrue(bad.isNotEmpty(), "${guard.id} has no controls/${guard.id}/bad/<case>/")
                assertTrue(good.isNotEmpty(), "${guard.id} has no controls/${guard.id}/good/<case>/")
            },
        ) + bad.map { case ->
            DynamicTest.dynamicTest("${guard.id}: bad/${case.name} is found") {
                val found = guard.findings(controlRepo(case))
                assertTrue(found.isNotEmpty(), "${guard.id} found nothing in bad/${case.name}")
            }
        } + good.map { case ->
            DynamicTest.dynamicTest("${guard.id}: good/${case.name} passes") {
                val found = guard.findings(controlRepo(case))
                assertTrue(found.isEmpty(), "${guard.id} flagged good/${case.name}:\n${describe(found)}")
            }
        }
    }

    @TestFactory
    fun theRealTreePassesEveryGuard(): List<DynamicTest> = Guards.all.map { guard ->
        DynamicTest.dynamicTest("${guard.id}: the real tree passes") {
            val found = guard.findings(repo)
            assertTrue(found.isEmpty(), "${guard.id}: ${guard.rule}\n${describe(found)}")
        }
    }

    @TestFactory
    fun armingIsHonest(): List<DynamicTest> = Guards.all.map { guard ->
        DynamicTest.dynamicTest("${guard.id}: arming is honest") {
            if (guard.armed) {
                assertTrue(guard.floor >= 1, "${guard.id} is armed with floor ${guard.floor}")
                val population = guard.population(repo)
                assertTrue(population >= guard.floor, "${guard.id} read $population, below its floor ${guard.floor}")
                for (path in guard.allowlist.keys) {
                    assertTrue(repo.exists(path), "${guard.id} allowlists $path, which does not exist")
                }
            } else {
                val id = guard.armedIn!!
                val why = "${guard.id} arms in $id, which is no `### $id` heading in docs/roadmap/phases"
                assertTrue(phaseHeadings.contains(id), why)
            }
            for ((path, reason) in guard.allowlist) {
                assertTrue(reason.isNotBlank(), "${guard.id} allowlists $path with no reason")
            }
        }
    }

    @Test
    fun everyGuardObjectIsRegistered() {
        val declared = guardSources().flatMap { declaredGuardObjects(it.readText()) }.toSet()
        val registered = Guards.all.map { it::class.simpleName!! }.toSet()
        assertTrue(declared.isNotEmpty(), "found no guard objects at all: the scan is broken")
        assertEquals(declared, registered, "declared under guards/src/main vs registered in Guards.all")
    }

    @Test
    fun theDeclarationScanSeesAMultiLineObject() {
        assertEquals(
            setOf("AGuard", "BGuard"),
            declaredGuardObjects(
                "object AGuard : FileGuard() {}\ninternal object BGuard :\n    Guard {}\nobject NotOne",
            ).toSet(),
        )
    }

    @Test
    fun guardIdsAreUnique() {
        val ids = Guards.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "duplicate guard ids: $ids")
    }

    @Test
    fun theClaudeMdTableMatchesTheRegistry() {
        val committed = committedGuardsTable(repo.read("CLAUDE.md"))
        assertNotNull(committed, "CLAUDE.md lost its guards-table markers")
        val why = "CLAUDE.md's guards table is stale: run ./gradlew :guards:guardsTable"
        assertEquals(renderGuardsTable(), committed, why)
    }

    /** One line per guard in the log and the job summary: armed or not, population and floor. */
    @Test
    fun reportTheGuards() {
        val lines = Guards.all.map { g ->
            val state = if (g.armed) "armed" else "unarmed until ${g.armedIn}"
            "[guards] ${g.id}: $state, population ${g.population(repo)}, floor ${g.floor}"
        }
        lines.forEach(::println)
        System.getenv("GITHUB_STEP_SUMMARY")?.let { summary ->
            val table = buildString {
                appendLine("### House guards")
                appendLine("| Guard | State | Population | Floor |")
                appendLine("|---|---|---|---|")
                for (g in Guards.all) {
                    val state = if (g.armed) "armed" else "unarmed (${g.armedIn})"
                    appendLine("| `${g.id}` | $state | ${g.population(repo)} | ${g.floor} |")
                }
            }
            Files.writeString(Path.of(summary), table, StandardOpenOption.CREATE, StandardOpenOption.APPEND)
        }
        assertEquals(Guards.all.size, lines.size)
    }

    private val phaseHeadings: Set<String> by lazy {
        repo.files(listOf("docs/roadmap/phases/*.md")).flatMap { path ->
            Regex("(?m)^### (P\\d+\\.\\d+[a-z]?) ").findAll(repo.read(path)).map { it.groupValues[1] }
        }.toSet()
    }

    private fun guardSources() = Files.walk(repo.root.resolve("guards/src/main")).use { w ->
        w.filter { it.toString().endsWith(".kt") }.toList()
    }

    private fun declaredGuardObjects(source: String): List<String> =
        Regex("\\bobject\\s+(\\w+Guard)\\b").findAll(SourceScanner.code(source)).map { it.groupValues[1] }.toList()
}
