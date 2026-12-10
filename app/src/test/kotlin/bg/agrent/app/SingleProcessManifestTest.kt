package bg.agrent.app

import android.content.Context
import android.content.pm.ComponentInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Every component of the MERGED manifest (ours and every library's) runs in the app's one
 * process. Token refresh must stay in one process: reusing a refresh token from a second
 * process revokes the whole token family.
 */
@RunWith(AndroidJUnit4::class)
class SingleProcessManifestTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun everyComponentRunsInTheAppProcess() {
        val flags = PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS
        val info = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        val components: List<ComponentInfo> =
            listOfNotNull(info.activities, info.services, info.receivers, info.providers).flatMap { it.toList() }

        assertTrue("no components were inspected; the lookup found nothing", components.isNotEmpty())
        for (component in components) {
            assertEquals("${component.name} runs in another process", context.packageName, component.processName)
        }
    }
}
