package bg.agrent.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Mirrors prisma/schema/journal.prisma `LogEntryType`. */
@Serializable
enum class LogEntryType {
    ACTIVITY, OBSERVATION, INPUT_APPLICATION, HARVEST, MAINTENANCE, OTHER;

    /** Bulgarian first — the operators using this are Bulgarian, and the web
     *  app's own journalEnums.logType.* reads this way. */
    val label: String
        get() = when (this) {
            ACTIVITY -> "Дейност"
            OBSERVATION -> "Наблюдение"
            INPUT_APPLICATION -> "Влагане"
            HARVEST -> "Прибиране на реколтата"
            MAINTENANCE -> "Поддръжка"
            OTHER -> "Друго"
        }
}

@Serializable
enum class LogEntryStatus {
    PLANNED, DONE;

    val label: String get() = if (this == PLANNED) "Планирано" else "Готово"
}

@Serializable
data class LogEntry(
    val id: String,
    val type: LogEntryType,
    val status: LogEntryStatus,
    val title: String,
    val notes: String? = null,
    val occurredAt: String,
    /**
     * Optimistic-concurrency counter. The server bumps it on every write, and
     * an edit must send back the version it SAW as `If-Match`. LogEntry is one
     * of only seven models in the schema carrying this, so do not assume a
     * sibling entity has it.
     */
    val version: Int? = null,
)

@Serializable
data class CreateLogEntry(
    val type: LogEntryType,
    val status: LogEntryStatus = LogEntryStatus.DONE,
    val title: String,
    val notes: String? = null,
    val occurredAt: String? = null,
)

/**
 * The list endpoint's paginated envelope.
 *
 * The key is `rows`, NOT `items`. The USE-CASE returns `{ items, pageInfo }`
 * and the ROUTE re-shapes it to `{ rows, nextCursor }` before responding. The
 * wire is what a client sees — this exact assumption cost the iOS client a
 * decode failure and a permanently empty list. Read the wire, not the use-case.
 */
@Serializable
data class JournalPage(
    val rows: List<LogEntry>,
    @SerialName("nextCursor") val nextCursor: String? = null,
)
