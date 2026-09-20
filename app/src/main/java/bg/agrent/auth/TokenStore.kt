package bg.agrent.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Keystore-backed token storage — the counterpart to iOS Keychain.
 *
 * ## The rotation trap
 *
 * The server rotates refresh tokens and revokes the whole FAMILY when it sees a
 * token reused. So the newest refresh token must be persisted on every refresh,
 * atomically with dropping the old one. Persisting the old one — or failing
 * half-way and keeping both — makes the next refresh look like a replay and
 * logs the user out for reasons that appear random.
 */
class TokenStore(context: Context) {

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "agrent.tokens",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    data class Tokens(val accessToken: String, val refreshToken: String, val expiresAtMs: Long) {
        /** Refresh a little early; a token that expires mid-flight costs a
         *  round trip and a 401 that looks like an auth bug in logs. */
        val isExpired: Boolean get() = System.currentTimeMillis() > expiresAtMs - 30_000
    }

    fun load(): Tokens? {
        val access = prefs.getString(KEY_ACCESS, null) ?: return null
        val refresh = prefs.getString(KEY_REFRESH, null) ?: return null
        return Tokens(access, refresh, prefs.getLong(KEY_EXPIRES, 0L))
    }

    /** Single commit — never two writes, or a crash between them strands the
     *  pair in a state the server will treat as a replay. */
    fun save(tokens: Tokens) {
        prefs.edit()
            .putString(KEY_ACCESS, tokens.accessToken)
            .putString(KEY_REFRESH, tokens.refreshToken)
            .putLong(KEY_EXPIRES, tokens.expiresAtMs)
            .commit()
    }

    fun clear() { prefs.edit().clear().commit() }

    private companion object {
        const val KEY_ACCESS = "access"
        const val KEY_REFRESH = "refresh"
        const val KEY_EXPIRES = "expires"
    }
}
