package bg.agrent.guards

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * The cases of P0.2c's test table, each asserting the MESSAGE, not just a count: a count can be
 * made up by a different finding (P0.2b's `@v4` mutation survived a count-only test that way).
 */
class TestLabMatrixGuardTest {

    private val devices = """
        # comment
        model=MediumPhone.arm,version=29
        model=MediumPhone.arm,version=33
        model=MediumPhone.arm,version=35
    """.trimIndent()

    private val workflow = """
        on:
          push:
            branches: [master]
            paths:
              - "app/**"
          workflow_dispatch:
            inputs:
              prove_red:
                type: boolean
              ref:
                type: string
        permissions:
          contents: read
        jobs:
          smoke:
            steps:
              - run: git ls-remote --exit-code "${'$'}URL" "refs/heads/${'$'}REF"
              - run: ./gradlew assembleDebug assembleDebugAndroidTest
              - run: umask 077
              - run: read -r line < .github/testlab-devices.txt
    """.trimIndent()

    private val build = "android { defaultConfig { minSdk = 29 } }"

    private fun messages(
        devices: String = this.devices,
        workflow: String = this.workflow,
        build: String = this.build,
        extra: Map<String, String> = emptyMap(),
    ): List<String> = TestLabMatrixGuard.findings(
        GuardTesting.tree(
            mapOf(
                TestLabMatrixGuard.DEVICES to devices,
                TestLabMatrixGuard.WORKFLOW to workflow,
                TestLabMatrixGuard.APP_BUILD to build,
            ) + extra,
        ),
    ).map { it.message }

    private fun assertOne(expected: String, actual: List<String>) {
        assertEquals(1, actual.size, actual.joinToString("\n"))
        assertTrue(actual.single().contains(expected), actual.single())
    }

    @Test
    fun theBaselinePasses() = assertEquals(emptyList<String>(), messages())

    @Test
    fun aListWithoutApi29IsFound() {
        val found = messages(devices = devices.replace("version=29", "version=34"))
        assertEquals(2, found.size, found.joinToString("\n"))
        assertTrue(found.any { "API levels are [33, 34, 35]" in it }, found.joinToString("\n"))
        assertTrue(found.any { "minSdk 29 is not among" in it }, found.joinToString("\n"))
    }

    @Test
    fun anExtraApiLevelIsFound() =
        assertOne("exactly [29, 33, 35]", messages(devices = devices + "\nmodel=MediumPhone.arm,version=36"))

    @Test
    fun aLineWithoutVersionIsFound() =
        assertTrue(messages(devices = devices + "\nmodel=MediumPhone.arm").any { "needs model=" in it })

    @Test
    fun aRaisedMinSdkMustStillBeOnTheList() =
        assertOne("minSdk 30 is not among", messages(build = build.replace("29", "30")))

    @Test
    fun aPullRequestTriggerIsFound() =
        assertOne("pull_request trigger", messages(workflow = workflow.replace("on:\n", "on:\n  pull_request:\n")))

    @Test
    fun aPullRequestTargetTriggerIsFound() =
        assertOne(
            "pull_request trigger",
            messages(workflow = workflow.replace("on:\n", "on:\n  pull_request_target:\n")),
        )

    @Test
    fun aPullRequestNamedInACommentIsFine() =
        assertEquals(emptyList<String>(), messages(workflow = "# never pull_request\n$workflow"))

    @Test
    fun theKeyWrittenBeforeTheBuildIsFound() {
        val swapped = workflow.replace(
            "      - run: ./gradlew assembleDebug assembleDebugAndroidTest\n      - run: umask 077",
            "      - run: umask 077\n      - run: ./gradlew assembleDebug assembleDebugAndroidTest",
        )
        assertOne("written before the Gradle build", messages(workflow = swapped))
    }

    @Test
    fun aMissingInputIsFound() =
        assertOne("the `prove_red` input", messages(workflow = workflow.replace("prove_red:", "provered:")))

    @Test
    fun aRefCheckThatIsNotABranchCheckIsFound() =
        assertOne("not checked to be a branch", messages(workflow = workflow.replace("refs/heads/", "refs/")))

    @Test
    fun aDeviceNamedInTheWorkflowIsFound() =
        assertOne("a device named in the workflow", messages(workflow = "$workflow\n      - run: echo --device-ids x"))

    @Test
    fun devicesFromAnotherFileAreFound() =
        assertOne("do not come from", messages(workflow = workflow.replace("testlab-devices.txt", "devices.txt")))

    @Test
    fun aDifferentPlayFilterIsFound() {
        val play = "on:\n  push:\n    paths:\n      - \"app/**\"\n      - \"core/**\"\n"
        assertOne("differ from", messages(extra = mapOf(TestLabMatrixGuard.PLAY_WORKFLOW to play)))
    }

    @Test
    fun anEqualPlayFilterPasses() {
        val play = "on:\n  push:\n    paths:\n      - app/**\n"
        assertEquals(emptyList<String>(), messages(extra = mapOf(TestLabMatrixGuard.PLAY_WORKFLOW to play)))
    }

    @Test
    fun aMissingDeviceListIsFound() {
        val found = TestLabMatrixGuard.findings(
            GuardTesting.tree(mapOf(TestLabMatrixGuard.WORKFLOW to workflow, TestLabMatrixGuard.APP_BUILD to build)),
        )
        assertOne("missing", found.map { it.message })
    }
}
