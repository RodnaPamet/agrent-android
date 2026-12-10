package bg.agrent.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The app's permanent identity (decision 4) and its device floor (decision 12). */
@RunWith(AndroidJUnit4::class)
class ApplicationIdentityTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun thePackageIsBgAgrentApp() {
        assertEquals("bg.agrent.app", context.packageName)
    }

    @Test
    fun theOldestSupportedAndroidIsTen() {
        assertEquals(29, context.applicationInfo.minSdkVersion)
    }

    @Test
    fun theTargetMeetsPlaysFloor() {
        val target = context.applicationInfo.targetSdkVersion
        assertTrue("targetSdk $target is below Play's floor ${BuildConfig.PLAY_TARGET_SDK_FLOOR}", target >= BuildConfig.PLAY_TARGET_SDK_FLOOR)
    }

    @Test
    fun theLabelIsAgrent() {
        assertEquals("Agrent", context.packageManager.getApplicationLabel(context.applicationInfo).toString())
    }
}
