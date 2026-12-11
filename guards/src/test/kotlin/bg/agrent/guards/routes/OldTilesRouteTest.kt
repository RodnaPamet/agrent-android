package bg.agrent.guards.routes

import bg.agrent.guards.GuardTesting
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/**
 * The iOS #130 path, pinned against the REAL snapshot (`testTheOldTilesRouteIsNotAccepted`): if it
 * ever matches, the matcher has gone loose enough to miss the defect it exists for. The positive
 * control in the same test fails when the snapshot is empty or unread.
 */
class OldTilesRouteTest {
    @Test
    fun theOldTilesRouteIsNotAccepted() {
        val inventory = RouteInventory.load(GuardTesting.repo.root)
        assertNull(inventory.route("/api/t/{tenantSlug}/agro/ndvi-tiles"), "#130's route reads as served")
        assertNotNull(inventory.route("/api/t/{tenantSlug}/agro/locations/{locationId}/ndvi-tiles"), "positive control")
    }
}
