package bg.agrent.guards

import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Break that proves it can fail: drop the `build` segment rule and `app/build/…` passes. */
class GitHygieneGuardTest {

    @Test
    fun theRealIndexIsCleanAndNotEmpty() {
        assertTrue(GitHygieneGuard.population(GuardTesting.repo) >= 1)
        assertTrue(GitHygieneGuard.findings(GuardTesting.repo).isEmpty())
    }

    @Test
    fun eachForbiddenPathIsFlagged() {
        listOf(
            "local.properties",
            "app/build/outputs/apk/debug/app-debug.apk",
            "core/build/classes/A.class",
            ".gradle/9.9.4/checksums.bin",
            "app/captures/trace.perfetto",
            "app/upload.jks",
            "release.keystore",
            "cert.p12",
            "keystore.properties",
            "app/google-services.json",
            "out/app-release.aab",
        ).forEach { assertNotNull(GitHygieneGuard.forbiddenReason(it), it) }
    }

    @Test
    fun ordinaryPathsPass() {
        listOf(
            "app/src/main/res/values/strings.xml",
            "build.gradle.kts",
            "build-logic/src/main/kotlin/agrent.jvm-library.gradle.kts",
            "gradle/wrapper/gradle-wrapper.jar",
            "guards/src/test/resources/controls/credentials/bad/keystore/upload.jks.txt",
        ).forEach { assertNull(GitHygieneGuard.forbiddenReason(it), it) }
    }
}
