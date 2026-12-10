package bg.agrent.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The P0.1 placeholder: «Agrent» and the version line the device milestone reads. */
@RunWith(AndroidJUnit4::class)
class PlaceholderScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun versionLine() = compose.onNodeWithText("Версия", substring = true)

    @Test
    fun theNameAndVersionAreShown() {
        compose.onNodeWithText("Agrent").assertIsDisplayed()
        versionLine().assertIsDisplayed()
        // A local build has versionCode 1, so the line is the version name alone.
        compose.onNodeWithText("Версия ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun twiceTheTextSizeStillFits() {
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        for (node in listOf(compose.onNodeWithText("Agrent"), versionLine())) {
            node.assertIsDisplayed()
            assertInside(root, node)
        }
    }

    @Test
    fun bothSurviveRecreation() {
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Agrent").assertIsDisplayed()
        versionLine().assertIsDisplayed()
    }

    @Test
    fun noInterpunctIsDrawn() {
        compose.onAllNodes(hasText("·", substring = true)).assertCountEquals(0)
    }

    private fun assertInside(root: androidx.compose.ui.geometry.Rect, node: SemanticsNodeInteraction) {
        val bounds = node.fetchSemanticsNode().boundsInRoot
        val inside = bounds.left >= root.left && bounds.right <= root.right &&
            bounds.top >= root.top && bounds.bottom <= root.bottom
        assertTrue("$bounds is not inside $root", inside)
    }
}
