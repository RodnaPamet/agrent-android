package bg.agrent.api

import bg.agrent.Config
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

object JournalApi {

    private val base: String get() = "/api/t/${Config.TENANT_SLUG}/journal"

    /**
     * The route returns a paginated envelope when `limit` is present and a bare
     * array otherwise. Ask for the envelope so paging has somewhere to go, and
     * decode defensively so the slice survives if the shape is the other one.
     */
    suspend fun list(client: ApiClient): List<LogEntry> {
        val body = client.getRaw("$base?limit=50")
        return runCatching {
            Json.decodeFromString(JournalPage.serializer(), body).rows
        }.getOrElse {
            Json.decodeFromString(ListSerializer(LogEntry.serializer()), body)
        }
    }

    /**
     * `idempotencyKey` is generated once by the CALLER and reused across
     * retries of the same logical create. Generating it here would mint a new
     * key per attempt and defeat the dedupe entirely — the failure mode being
     * duplicate journal entries after a flaky connection, which is exactly what
     * the header exists to prevent.
     */
    suspend fun create(
        client: ApiClient,
        entry: CreateLogEntry,
        idempotencyKey: String,
    ): LogEntry = client.post(base, entry, CreateLogEntry.serializer(), LogEntry.serializer(), idempotencyKey)
}
