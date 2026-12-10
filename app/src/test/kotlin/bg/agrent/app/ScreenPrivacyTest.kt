package bg.agrent.app

import java.io.File
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The recents cover is an API 33+ call; on 29-32 it must do nothing (P17.3a decides the fallback). */
@RunWith(AndroidJUnit4::class)
class ScreenPrivacyTest {
    private val calls = mutableListOf<Boolean>()
    private val policy = WindowPolicy { calls += it }

    @Test
    @Config(sdk = [33])
    fun onThirtyThreeTheCoverHidesTheScreenshot() {
        ScreenPrivacy.cover(policy, on = true)
        ScreenPrivacy.cover(policy, on = false)
        assertEquals(listOf(false, true), calls)
    }

    @Test
    @Config(sdk = [29])
    fun onTwentyNineTheCoverDoesNothing() {
        ScreenPrivacy.cover(policy, on = true)
        assertTrue(calls.isEmpty())
    }

    @Test
    fun thePlaceholderNeverCoversItself() {
        val source = File("src/main/kotlin/bg/agrent/app/MainActivity.kt")
        assertTrue("expected to run from the :app module directory", source.isFile)
        assertFalse(source.readText().contains("ScreenPrivacy"))
    }
}
