package bg.agrent.auth

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * PKCE, S256 only.
 *
 * The server refuses `plain` outright — it offers no proof of possession, so a
 * stolen authorization code could be exchanged by anyone. Do not add a fallback.
 *
 * Base64 flags: URL_SAFE | NO_PADDING | NO_WRAP. Miss NO_WRAP and the encoder
 * inserts newlines, which travel into the query string and produce an opaque
 * `invalid_request` rather than anything naming the real cause.
 */
class Pkce private constructor(val verifier: String, val challenge: String) {

    companion object {
        private const val FLAGS = Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP

        fun generate(): Pkce {
            // RFC 7636 allows 43..128 chars; 32 random bytes encodes to 43.
            val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            val verifier = Base64.encodeToString(bytes, FLAGS)
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(verifier.toByteArray(Charsets.US_ASCII))
            return Pkce(verifier, Base64.encodeToString(digest, FLAGS))
        }
    }
}
