package bg.agrent

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.lifecycle.lifecycleScope
import bg.agrent.journal.JournalScreen
import kotlinx.coroutines.launch

/**
 * `android:launchMode="singleTask"` in the manifest is load-bearing: the OAuth
 * callback must reach THIS instance, which still holds the PKCE verifier. A
 * second instance would receive the code with no verifier and fail.
 */
class MainActivity : ComponentActivity() {

    private val app get() = application as AgrentApp

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleCallback(intent)
        setContent { MaterialTheme { JournalScreen(app) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleCallback(intent)
    }

    private fun handleCallback(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme != Config.redirectScheme) return
        lifecycleScope.launch { app.auth.complete(uri) }
    }
}
