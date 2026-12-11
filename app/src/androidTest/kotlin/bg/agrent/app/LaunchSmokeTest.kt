package bg.agrent.app

import android.content.pm.ActivityInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import bg.agrent.core.AppVersion
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The launch smoke Firebase Test Lab runs on API 29, 33 and 35 (decision 15, P0.2c).
 *
 * Robolectric already covers the placeholder screen on the JVM. This test exists for what only a
 * real Android runtime can show: the app starts on the device's own framework, the version line
 * the owner reads on the phone is there, and the screen survives a rotation and a recreate (the
 * two things that destroy an activity in the field).
 *
 * The instrumentation argument `agrentExpectFailure=true` (the workflow's `prove_red` input) makes
 * the test assert a string that does not exist. A dispatch with it must go RED; one that stays green
 * proves the lane is not running this test at all, which a zero-test-case check alone cannot tell
 * from "ran and passed".
 */
@RunWith(AndroidJUnit4::class)
class LaunchSmokeTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val versionLine: String
        get() {
            val version = checkNotNull(AppVersion.text(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)) {
                "a real build always has a version name"
            }
            return compose.activity.getString(R.string.version_label, version)
        }

    private fun assertScreenShown() {
        compose.onNodeWithText(compose.activity.getString(R.string.app_name)).assertIsDisplayed()
        compose.onNodeWithText(versionLine).assertIsDisplayed()
    }

    @Test
    fun launchesShowsTheVersionAndSurvivesRotationAndRecreate() {
        if (expectFailure()) {
            compose.onNodeWithText(NOT_ON_SCREEN).assertIsDisplayed()
        }

        assertScreenShown()

        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
        assertScreenShown()
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
        assertScreenShown()

        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        assertScreenShown()
    }

    private fun rotate(orientation: Int) {
        compose.activityRule.scenario.onActivity { it.requestedOrientation = orientation }
        compose.waitForIdle()
    }

    private fun expectFailure(): Boolean =
        InstrumentationRegistry.getArguments().getString(EXPECT_FAILURE_ARGUMENT) == "true"

    private companion object {
        const val EXPECT_FAILURE_ARGUMENT = "agrentExpectFailure"
        const val NOT_ON_SCREEN = "agrent-expect-failure: this text is never on screen"
    }
}
