package bg.agrent.auth

import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import bg.agrent.Config
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

/**
 * PKCE authorization-code sign-in against the /api/auth/native endpoints.
 *
 * Flow: start -> Custom Tab -> system browser redirects to
 * `bg.agrent.android://auth/callback?code=...` -> MainActivity's singleTask
 * intent-filter delivers it here -> exchange for tokens.
 *
 * The verifier is held in memory between `begin()` and `complete()`. It must
 * survive the browser round trip, which is why MainActivity is `singleTask`:
 * a second activity instance would take the callback with a fresh, empty
 * AuthClient and fail with `invalid_grant`.
 */
class AuthClient(private val store: TokenStore) {

    private var pending: Pkce? = null
    private val json = Json { ignoreUnknownKeys = true }

    /** Opens the browser. Returns nothing; the answer arrives as an intent. */
    fun begin(context: Context) {
        val pkce = Pkce.generate().also { pending = it }
        val uri = Uri.parse(Config.baseUrl + "/api/auth/native/start").buildUpon()
            .appendQueryParameter("redirect_uri", Config.redirectUri)
            .appendQueryParameter("code_challenge", pkce.challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .build()
        CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, uri)
    }

    /**
     * Call from MainActivity.onNewIntent with the callback URI.
     * Returns true when tokens were stored.
     */
    suspend fun complete(callback: Uri): Result<Unit> {
        val verifier = pending?.verifier
            ?: return Result.failure(IllegalStateException(
                "no PKCE verifier in memory — the callback reached a fresh " +
                "activity instance. Check MainActivity is android:launchMode=\"singleTask\"."
            ))
        val code = callback.getQueryParameter("code")
            ?: return Result.failure(IllegalStateException(
                callback.getQueryParameter("error") ?: "callback carried no code"
            ))
        return runCatching { exchange(code, verifier) }.also { pending = null }
    }

    private suspend fun exchange(code: String, verifier: String) = withContext(Dispatchers.IO) {
        val conn = (URL(Config.baseUrl + "/api/auth/native/exchange").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            doOutput = true
            connectTimeout = 15_000
        }
        conn.outputStream.use {
            it.write("""{"code":"$code","code_verifier":"$verifier","redirect_uri":"${Config.redirectUri}"}""".toByteArray())
        }
        val status = conn.responseCode
        val text = (if (status >= 400) conn.errorStream else conn.inputStream)
            ?.bufferedReader()?.use { r -> r.readText() } ?: ""
        conn.disconnect()

        if (status >= 400) {
            // Name the likely cause rather than echoing `invalid_grant`. All
            // three of scheme-here / intent-filter / server allowlist must agree.
            if (text.contains("redirect_uri_not_allowed")) {
                error(
                    "redirect_uri_not_allowed — ${Config.redirectUri} is not on the " +
                    "server's NATIVE_AUTH_REDIRECT_ALLOWLIST, or the container was " +
                    "restarted rather than RECREATED (env_file is read at creation)."
                )
            }
            error("exchange failed ($status): $text")
        }
        val obj = json.parseToJsonElement(text) as JsonObject
        store.save(
            TokenStore.Tokens(
                accessToken = obj["accessToken"]!!.jsonPrimitive.content,
                refreshToken = obj["refreshToken"]!!.jsonPrimitive.content,
                expiresAtMs = System.currentTimeMillis() + 10 * 60 * 1000,
            )
        )
    }

    fun signOut() { store.clear() }
    fun isSignedIn(): Boolean = store.load() != null
}
