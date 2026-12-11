package bg.agrent.guards.routes

import java.nio.file.Path
import kotlin.io.path.readText

/**
 * `contract/agri-saas-routes.txt`: a snapshot of agri-saas's append-only route inventory, stamped
 * with the commit it was read at (scripts/refresh-agri-saas-routes.sh). The port of `Inventory`
 * in `agrent-ios/Tests/RouteContractTests.swift`.
 *
 * Line format: `<live|retired> <documented|undocumented> <path>[ <reason>]`; `#` lines are
 * comments and `# sha <40 hex>` is the stamp.
 */
class RouteInventory(val sha: String, val routes: List<Route>, val headerCounts: Pair<Int, Int>?) {

    data class Route(val path: String, val live: Boolean, val documented: Boolean, val reason: String?)

    enum class Outcome { LIVE_DOCUMENTED, LIVE_UNDOCUMENTED, RETIRED, PENDING, ABSENT }

    /** [failure] is the line a test prints; null for the outcomes that pass. */
    data class Classification(val outcome: Outcome, val failure: String?)

    /**
     * The route a template is served by, matched by SEGMENT SHAPE: `{…}` matches any `{…}`, a
     * literal matches only itself. Live wins over retired, because a server-side rename of a
     * PARAMETER retires `/x/{id}` and adds `/x/{xId}`: one shape, and nothing broke.
     */
    fun route(template: String): Route? {
        val s = shape(template)
        val hits = routes.filter { shape(it.path) == s }
        return hits.firstOrNull { it.live } ?: hits.firstOrNull()
    }

    /**
     * Five outcomes. Absent AND pending is the one tolerated absence; a pending route the snapshot
     * has, even as retired, falls through to the ordinary outcomes.
     */
    fun classify(template: String, pending: Map<String, String> = emptyMap()): Classification {
        val route = route(template)
            ?: return if (template in pending) {
                Classification(Outcome.PENDING, null)
            } else {
                Classification(
                    Outcome.ABSENT,
                    "ABSENT   $template — agri-saas ${sha.take(SHORT_SHA)} serves no route of this shape",
                )
            }
        return when {
            route.live && route.documented -> Classification(Outcome.LIVE_DOCUMENTED, null)
            route.live -> Classification(Outcome.LIVE_UNDOCUMENTED, null)
            else -> Classification(
                Outcome.RETIRED,
                "RETIRED  $template — agri-saas retired ${route.path}: ${route.reason ?: "no reason given"}",
            )
        }
    }

    companion object {
        const val SNAPSHOT = "contract/agri-saas-routes.txt"
        private const val SHORT_SHA = 12
        private const val MIN_ROUTES = 300
        private const val FIELDS = 3
        private val STATUSES = setOf("live", "retired")
        private val DOCUMENTATION = setOf("documented", "undocumented")
        private val SHA = Regex("^[0-9a-f]{40}$")
        private val COUNTS = Regex("^# from .*: (\\d+) live, (\\d+) retired$")

        fun shape(template: String): String = template.split('/').joinToString("/") {
            if (it.startsWith("{") && it.endsWith("}")) "{}" else it
        }

        fun parse(text: String): RouteInventory {
            var sha = ""
            var counts: Pair<Int, Int>? = null
            val routes = mutableListOf<Route>()
            for (line in text.lines()) {
                if (line.startsWith("# sha ")) sha = line.removePrefix("# sha ")
                COUNTS.find(line)?.let { counts = it.groupValues[1].toInt() to it.groupValues[2].toInt() }
                if (line.isBlank() || line.startsWith("#")) continue
                val f = line.trim().split(Regex(" +"), limit = FIELDS)
                val known = f.size == FIELDS && f[0] in STATUSES && f[1] in DOCUMENTATION
                require(known) {
                    "not a route line: $line"
                }
                val rest = f[2].split(" ", limit = 2)
                routes += Route(rest[0], f[0] == "live", f[1] == "documented", rest.getOrNull(1))
            }
            return RouteInventory(sha, routes, counts)
        }

        /**
         * The vendored snapshot, checked: a truncated or reformatted file must not pass as "nothing
         * is served" (every path ABSENT), or worse, as a partial list.
         */
        fun load(repoRoot: Path): RouteInventory {
            val inventory = parse(repoRoot.resolve(SNAPSHOT).readText())
            val problems = inventory.problems()
            check(problems.isEmpty()) { "$SNAPSHOT is malformed:\n" + problems.joinToString("\n") }
            return inventory
        }
    }

    /** Why this inventory is not a trustworthy snapshot; empty when it is. */
    fun problems(): List<String> = buildList {
        if (!SHA.matches(sha)) add("the `# sha` stamp is not 40 hex: '$sha'")
        if (routes.size <= MIN_ROUTES) add("only ${routes.size} routes (a real snapshot has more than $MIN_ROUTES)")
        val paths = routes.map { it.path }
        if (paths.toSet().size != paths.size) add("duplicate paths")
        val bytes = paths.map { it.toByteArray(Charsets.UTF_8) }
        val unsorted = bytes.zipWithNext().any { (a, b) -> java.util.Arrays.compareUnsigned(a, b) > 0 }
        if (unsorted) add("paths are not byte-sorted")
        val live = routes.count { it.live }
        if (headerCounts != live to routes.size - live) {
            add("header counts $headerCounts do not match the lines ($live live, ${routes.size - live} retired)")
        }
    }
}
