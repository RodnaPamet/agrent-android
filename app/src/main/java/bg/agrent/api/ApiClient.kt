package bg.agrent.api

import bg.agrent.Config
import bg.agrent.auth.TokenStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

/**
 * One place that knows about bearer tokens, refresh and idempotency.
 *
 * Two behaviours matter more than they look:
 *
 * 1. **Refresh ONCE on a 401, then retry — under a single-flight lock.**
 *    A screen firing three requests concurrently would otherwise refresh three
 *    times. Because the server ROTATES refresh tokens and revokes the family on
 *    reuse, two concurrent refreshes look exactly like a stolen-token replay
 *    and log the user out.
 *
 * 2. **`Idempotency-Key` on every create.** The caller supplies it and reuses
 *    it across retries of the same logical write.
 */
class ApiClient(private val store: TokenStore) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val refreshLock = Mutex()

    class HttpError(val status: Int, val body: String) : Exception("HTTP $status: $body")

    /** Server said the row moved under us. `currentVersion` is what to resend
     *  as `If-Match` for take-server, or to show in a "reload?" prompt. */
    class Conflict(val currentVersion: Int?, body: String) : Exception(body)

    /** 426 — this client build is too old for the endpoint. Surface it as an
     *  upgrade prompt, never as a generic failure: retrying cannot fix it. */
    class UpgradeRequired(body: String) : Exception(body)

    suspend fun getRaw(path: String): String = send("GET", path, null, null)

    suspend fun <B, T> post(
        path: String,
        body: B,
        bodySer: KSerializer<B>,
        respSer: KSerializer<T>,
        idempotencyKey: String,
    ): T {
        val text = send("POST", path, json.encodeToString(bodySer, body), idempotencyKey)
        return json.decodeFromString(respSer, text)
    }

    /**
     * EDITS must send `If-Match: <version>` — digits only, no quotes, no W/.
     *
     * The version increment sits INSIDE the If-Match guard on the server, so a
     * write sent without it silently takes last-write-wins and any later
     * optimistic lock is then reasoning about a version that never existed.
     * Treat If-Match as mandatory rather than optional.
     */
    suspend fun <B, T> patch(
        path: String,
        body: B,
        bodySer: KSerializer<B>,
        respSer: KSerializer<T>,
        ifMatchVersion: Int,
    ): T {
        val text = send("PATCH", path, json.encodeToString(bodySer, body), null, ifMatchVersion)
        return json.decodeFromString(respSer, text)
    }

    private suspend fun send(
        method: String,
        path: String,
        body: String?,
        idempotencyKey: String?,
        ifMatchVersion: Int? = null,
        isRetry: Boolean = false,
    ): String = withContext(Dispatchers.IO) {
        var tokens = store.load() ?: throw HttpError(401, "not signed in")
        if (tokens.isExpired) tokens = refresh(tokens)

        val conn = (URL(Config.baseUrl + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            setRequestProperty("Authorization", "Bearer ${tokens.accessToken}")
            setRequestProperty("Accept", "application/json")
            idempotencyKey?.let { setRequestProperty("Idempotency-Key", it) }
            ifMatchVersion?.let { setRequestProperty("If-Match", it.toString()) }
            if (body != null) {
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
            }
            connectTimeout = 15_000
            readTimeout = 30_000
        }
        body?.let { conn.outputStream.use { os -> os.write(it.toByteArray()) } }

        val status = conn.responseCode
        val text = (if (status >= 400) conn.errorStream else conn.inputStream)
            ?.bufferedReader()?.use { it.readText() } ?: ""
        conn.disconnect()

        when {
            status == 401 && !isRetry -> {
                refresh(tokens)
                return@withContext send(method, path, body, idempotencyKey, ifMatchVersion, isRetry = true)
            }
            status == 409 -> throw Conflict(currentVersionOf(text), text)
            status == 426 -> throw UpgradeRequired(text)
            status >= 400 -> throw HttpError(status, text)
        }
        text
    }

    /**
     * The 409 body nests the version: `{ error: { details: { currentVersion } } }`.
     * Confirmed against the wire — reading it from the top level yields null and
     * a "reload" prompt that cannot tell the user what changed.
     */
    private fun currentVersionOf(body: String): Int? = runCatching {
        val root = json.parseToJsonElement(body) as? JsonObject ?: return null
        val details = (root["error"] as? JsonObject)?.get("details") as? JsonObject
            ?: root["details"] as? JsonObject ?: return null
        details["currentVersion"]?.jsonPrimitive?.content?.toIntOrNull()
    }.getOrNull()

    /** Single-flight: concurrent callers await the SAME refresh. */
    private suspend fun refresh(current: TokenStore.Tokens): TokenStore.Tokens =
        refreshLock.withLock {
            // Another coroutine may have refreshed while we queued. Re-read
            // before spending the refresh token — spending it twice is exactly
            // the replay the server revokes the family for.
            store.load()?.let { if (it.refreshToken != current.refreshToken) return@withLock it }

            val conn = (URL(Config.baseUrl + "/api/auth/token/refresh").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 15_000
            }
            conn.outputStream.use { it.write("""{"refreshToken":"${current.refreshToken}"}""".toByteArray()) }
            val status = conn.responseCode
            val text = (if (status >= 400) conn.errorStream else conn.inputStream)
                ?.bufferedReader()?.use { r -> r.readText() } ?: ""
            conn.disconnect()
            if (status >= 400) {
                store.clear()
                throw HttpError(status, text)
            }
            val obj = json.parseToJsonElement(text) as JsonObject
            val fresh = TokenStore.Tokens(
                accessToken = obj["accessToken"]!!.jsonPrimitive.content,
                refreshToken = obj["refreshToken"]!!.jsonPrimitive.content,
                expiresAtMs = System.currentTimeMillis() + 10 * 60 * 1000,
            )
            store.save(fresh)   // newest token persisted atomically
            fresh
        }
}
