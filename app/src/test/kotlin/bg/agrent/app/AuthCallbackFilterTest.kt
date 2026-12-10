package bg.agrent.app

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The OAuth callback reaches exactly MainActivity, and only for the allowlisted scheme and
 * host. The negative cases are what make the positive one meaningful: a filter matching
 * everything would pass the first assertion and fail them.
 */
@RunWith(AndroidJUnit4::class)
class AuthCallbackFilterTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun resolve(uri: String): List<String> {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .setPackage(context.packageName)
        return context.packageManager
            .queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
            .map { it.activityInfo.name }
    }

    @Test
    fun theCallbackOpensMainActivity() {
        assertEquals(
            listOf(MainActivity::class.java.name),
            resolve("${BuildConfig.AUTH_SCHEME}://auth/callback?code=x"),
        )
    }

    @Test
    fun theSchemeIsTheAllowlistedOne() {
        assertEquals("bg.agrent.android", BuildConfig.AUTH_SCHEME)
        assertEquals("bg.agrent.android://auth/callback", AuthRedirect.uri)
    }

    @Test
    fun otherSchemesAndHostsOpenNothing() {
        assertTrue(resolve("bg.agrent.app://auth/callback?code=x").isEmpty())
        assertTrue(resolve("bg.agrent.android://elsewhere/callback").isEmpty())
    }

    @Test
    fun mainActivityIsSingleTask() {
        // Read through the package info: Robolectric does not implement getActivityInfo with
        // ComponentInfoFlags, and the int overload is deprecated (a warning is an error here).
        val activities = context.packageManager
            .getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong()),
            )
            .activities.orEmpty()
        val main = activities.single { it.name == MainActivity::class.java.name }
        assertEquals(ActivityInfo.LAUNCH_SINGLE_TASK, main.launchMode)
    }
}
