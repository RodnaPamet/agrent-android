package bg.agrent.guards.routes

import bg.agrent.guards.GuardTesting
import bg.agrent.guards.routes.RouteInventory.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * The route contract's inventory half, ported from `RouteContractTests.swift`. Breaks that prove it
 * can fail: let a literal segment match a `{…}` one (the parameter test fails); prefer retired over
 * live (the outcome test fails); drop the sort check (the shuffled snapshot passes).
 */
class RouteInventoryTest {

    @Test
    fun theVendoredSnapshotIsWellFormed() {
        val inventory = RouteInventory.load(GuardTesting.repo.root)
        assertTrue(Regex("^[0-9a-f]{40}$").matches(inventory.sha))
        assertTrue(inventory.problems().isEmpty(), inventory.problems().toString())
    }

    @Test
    fun theOutcomesOnAKnownInventory() {
        val inv = RouteInventory.parse(
            """
            # sha 0123
            retired documented   /api/t/{tenantSlug}/agro/ndvi-tiles moved under /agro/locations (#1087)
            live    undocumented /api/t/{tenantSlug}/admin/members
            retired undocumented /api/t/{tenantSlug}/things/{id}
            live    documented   /api/t/{tenantSlug}/things/{thingId}
            """.trimIndent(),
        )
        assertEquals("0123", inv.sha)
        val retired = inv.classify("/api/t/{tenantSlug}/agro/ndvi-tiles")
        assertEquals(Outcome.RETIRED, retired.outcome)
        assertTrue(retired.failure!!.contains("moved under /agro/locations (#1087)"), retired.failure)
        assertEquals(Outcome.LIVE_UNDOCUMENTED, inv.classify("/api/t/{tenantSlug}/admin/members").outcome)
        assertEquals(Outcome.LIVE_DOCUMENTED, inv.classify("/api/t/{tenantSlug}/things/{x}").outcome)
        assertEquals(Outcome.ABSENT, inv.classify("/api/t/{tenantSlug}/nope").outcome)
        assertThrows<IllegalArgumentException> { RouteInventory.parse("gone documented /api/x") }
    }

    @Test
    fun parameterNamesDoNotHaveToAgree() {
        val inv = inventoryOf("/api/t/{tenantSlug}/tasks/{id}/status")
        assertNotNull(inv.route("/api/t/{tenantSlug}/tasks/{taskId}/status"))
        assertNull(inv.route("/api/t/{tenantSlug}/tasks/status/{taskId}"))
        assertNull(inv.route("/api/t/{tenantSlug}/tasks/{taskId}"))
        val loose = inventoryOf("/api/t/{tenantSlug}/agro/{x}")
        assertNull(loose.route("/api/t/{tenantSlug}/agro/ndvi-tiles"), "a literal segment never matches a parameter")
    }

    private fun inventoryOf(path: String) =
        RouteInventory("x", listOf(RouteInventory.Route(path, live = true, documented = true, reason = null)), null)

    @Test
    fun pendingToleratesAbsenceOnly() {
        val pending = mapOf("/api/auth/native/later" to "a synthetic pending route")
        val retired = RouteInventory.parse("# sha 0123\nretired documented   /api/auth/native/later withdrawn")
        assertEquals(Outcome.RETIRED, retired.classify("/api/auth/native/later", pending).outcome)
        val empty = RouteInventory("x", emptyList(), null)
        assertEquals(Outcome.PENDING, empty.classify("/api/auth/native/later", pending).outcome)
        assertEquals(Outcome.ABSENT, empty.classify("/api/auth/native/nope", pending).outcome)
    }

    @Test
    fun aBrokenSnapshotIsRefused() {
        val lines = (1..301).map { "live    documented   /api/r%03d".format(it) }
        val good = "# sha ${"a".repeat(40)}\n# from x at main: 301 live, 0 retired\n" + lines.joinToString("\n")
        assertTrue(RouteInventory.parse(good).problems().isEmpty(), RouteInventory.parse(good).problems().toString())
        val shuffled = good.replace("/api/r001", "/api/r999")
        assertTrue(RouteInventory.parse(shuffled).problems().any { it.contains("byte-sorted") })
        val miscounted = good.replace("301 live", "300 live")
        assertTrue(RouteInventory.parse(miscounted).problems().any { it.contains("header counts") })
        val unstamped = good.replace("# sha ", "# shaa ")
        assertTrue(RouteInventory.parse(unstamped).problems().any { it.contains("sha") })
    }
}
