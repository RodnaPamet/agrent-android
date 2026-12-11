package bg.agrent.guards

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Break that proves it can fail: accept `@v4` as pinned. Counting findings alone missed that break
 * (measured: a missing version comment stood in for the missing pin), so each case names its finding.
 */
class WorkflowShapeGuardTest {

    @Test
    fun anUnpinnedWorkflowWithoutPermissionsIsTwoFindings() {
        val found = GuardTesting.findings(
            WorkflowShapeGuard,
            ".github/workflows/x.yml" to
                "name: x\non: push\njobs:\n  a:\n    steps:\n      - uses: actions/checkout@v4\n",
        )
        assertEquals(2, found.size, GuardTesting.describe(found))
        assertTrue(found.any { it.message.contains("not pinned to a full commit SHA") }, GuardTesting.describe(found))
        assertTrue(found.any { it.message.contains("no top-level permissions") }, GuardTesting.describe(found))
    }

    @Test
    fun aTagWithAVersionCommentIsStillUnpinned() {
        val found = GuardTesting.findings(
            WorkflowShapeGuard,
            ".github/workflows/x.yml" to "permissions:\n  contents: read\nsteps:\n  - uses: actions/checkout@v4 # v4\n",
        )
        assertEquals(listOf("actions/checkout@v4 is not pinned to a full commit SHA"), found.map { it.message })
    }

    @Test
    fun aSkipMarkerIsFoundInAScriptAndAWorkflow() {
        // Built at runtime: this file must not carry the marker either.
        val marker = "[" + "skip" + " ci" + "]"
        val found = GuardTesting.findings(
            WorkflowShapeGuard,
            "scripts/release.sh" to "git commit -m \"bump $marker\"\n",
            ".github/workflows/y.yml" to "permissions:\n  contents: read\nrun: echo ${marker.uppercase()}\n",
        )
        assertEquals(setOf("scripts/release.sh", ".github/workflows/y.yml"), found.map { it.path }.toSet())
    }

    @Test
    fun ciYmlMustKeepTheConcurrencyBlock() {
        val ci = ".github/workflows/ci.yml" to "permissions:\n  contents: read\n"
        val found = GuardTesting.findings(WorkflowShapeGuard, ci)
        assertTrue(found.any { it.message.contains("concurrency") }, GuardTesting.describe(found))
    }

    @Test
    fun theRealWorkflowsAreRead() {
        assertTrue(WorkflowShapeGuard.population(GuardTesting.repo) >= WorkflowShapeGuard.floor)
        assertTrue(WorkflowShapeGuard.findings(GuardTesting.repo).isEmpty())
    }
}
