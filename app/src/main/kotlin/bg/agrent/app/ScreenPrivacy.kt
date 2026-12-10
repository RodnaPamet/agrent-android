package bg.agrent.app

import android.app.Activity
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Hides a screen from the recents thumbnail while it shows something private (the farm
 * profile, later). Mirrors the privacy cover in agrent-ios FarmProfileView.swift.
 *
 * On API 33+ it asks the system not to keep a recents screenshot. On API 29-32 there is no
 * such call and it does nothing here; the farm-profile phase (P17.3a) decides the fallback.
 * Nothing uses it yet.
 */
object ScreenPrivacy {
    fun cover(policy: WindowPolicy, on: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            policy.setRecentsScreenshotEnabled(!on)
        }
    }
}

/** The window call ScreenPrivacy makes, behind an interface so a test can observe it. */
fun interface WindowPolicy {
    fun setRecentsScreenshotEnabled(enabled: Boolean)
}

class ActivityWindowPolicy(private val activity: Activity) : WindowPolicy {
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun setRecentsScreenshotEnabled(enabled: Boolean) {
        activity.setRecentsScreenshotEnabled(enabled)
    }
}
