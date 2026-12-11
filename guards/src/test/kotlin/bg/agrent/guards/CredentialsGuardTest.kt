package bg.agrent.guards

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * No credential anywhere, fixtures included, so every control here is ASSEMBLED AT RUNTIME from
 * fragments: a literal token in this file would be the defect. Break that proves it can fail: drop
 * the JWT pattern from CredentialsGuard and the `jwt` control below finds nothing.
 */
class CredentialsGuardTest {

    @Test
    fun theTreeHoldsNoCredentialAndWasReallyRead() {
        val found = CredentialsGuard.findings(GuardTesting.repo)
        assertTrue(found.isEmpty(), GuardTesting.describe(found))
        assertTrue(CredentialsGuard.population(GuardTesting.repo) > 30)
    }

    @Test
    fun eachCredentialShapeIsFound() {
        val controls = mapOf(
            "pat.txt" to "token = " + "gh" + "p_" + "A".repeat(36),
            "fine-grained.txt" to "github" + "_pat_" + "A".repeat(30),
            "jwt.txt" to "Bearer " + "ey" + "J" + "a".repeat(24) + "." + "b".repeat(24) + "." + "c".repeat(10),
            "google.txt" to "\"current_key\": \"" + "AI" + "za" + "B".repeat(35) + "\"",
            "pem.txt" to "-----" + "BEGIN " + "RSA PRIVATE" + " KEY-----",
            "service-account.json" to "{\"" + "private" + "_key\": \"x\"}",
            "upload.jks" to "",
            "release.keystore" to "",
            "keystore.properties" to "storePassword=x",
        )
        val repo = GuardTesting.tree(controls)
        val found = CredentialsGuard.findings(repo).map { it.path }.toSet()
        for (name in controls.keys) assertTrue(name in found, "$name was not found")
    }

    @Test
    fun ordinaryTextIsNotACredential() {
        val repo = GuardTesting.tree(mapOf("notes.md" to "eyJ is how a JWT starts; AIza is a Google key prefix."))
        assertTrue(CredentialsGuard.findings(repo).isEmpty())
    }
}
