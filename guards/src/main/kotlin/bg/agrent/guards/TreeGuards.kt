package bg.agrent.guards

/**
 * No credential in the tree, fixtures and test sources included. The patterns are the iOS
 * `No credentials in the tree` step plus the Android-specific ones: a Google API key (what a
 * `google-services.json` carries), a PEM private key, a service-account `"private_key"` field,
 * and a signing keystore by its file name.
 *
 * Its own controls are built at runtime from fragments (CredentialsGuardTest): a token-shaped
 * literal anywhere in the repo, a test included, is the defect this guard exists for.
 */
object CredentialsGuard : FileGuard() {
    override val id = "credentials"
    override val rule = "No GitHub token, JWT, Google API key, PEM private key, \"private_key\" field " +
        "or signing keystore anywhere in the tree"
    override val scope = listOf("**")
    override val floor = FILES_IN_A_REAL_TREE
    override val armedIn: String? = null

    private val contentPatterns = listOf(
        Regex("github_pat_[A-Za-z0-9_]{20,}|gh[po]_[A-Za-z0-9]{30,}") to "a GitHub token",
        Regex("eyJ[A-Za-z0-9_-]{20,}\\.[A-Za-z0-9_-]{20,}\\.") to "something JWT-shaped (an access token?)",
        Regex("AIza[0-9A-Za-z_-]{35}") to "a Google API key",
        Regex("-----BEGIN ([A-Z]+ )?PRIVATE KEY-----") to "a PEM private key",
        Regex("\"private_key\"\\s*:") to "a service-account \"private_key\" field",
    )

    private val keystoreExtensions = listOf(".jks", ".keystore", ".p12")

    /** The P0.1 tree already has more than 30 text files; fewer means the walk lost most of it. */
    private const val FILES_IN_A_REAL_TREE = 31

    /** Text files only: a binary (the wrapper jar) is read for its NAME, not its bytes. */
    override fun population(repo: Repo): Int = scoped(repo).count { !repo.isBinary(it) }

    override fun findings(repo: Repo): List<Finding> = scoped(repo).filterNot(::isAllowlisted).flatMap { path ->
        val name = path.substringAfterLast('/')
        val byName = if (keystoreExtensions.any { name.endsWith(it) } || name == "keystore.properties") {
            listOf(Finding(path, 1, "a signing keystore or its passwords is in the tree"))
        } else {
            emptyList()
        }
        byName + if (repo.isBinary(path)) emptyList() else check(path, repo.read(path))
    }

    override fun check(path: String, text: String): List<Finding> =
        contentPatterns.flatMap { (pattern, what) -> matchFindings(path, text, pattern, "$what is committed") }
}

/**
 * Nothing machine-local or secret is TRACKED. The one guard that reads `git ls-files` rather than
 * the filesystem, because the rule is about what git holds, not about what is on disk: a local
 * `local.properties` is expected, a committed one is not.
 */
object GitHygieneGuard : Guard {
    override val id = "git-hygiene"
    override val rule = "git tracks no local.properties, build output, .gradle/, captures/, keystore, " +
        "google-services.json, APK or AAB"
    override val scope = listOf("git ls-files")
    override val floor = 1
    override val allowlist: Map<String, String> = emptyMap()
    override val armedIn: String? = null

    /** Why [path] must not be tracked, or null. Public so the matcher is tested on its own. */
    fun forbiddenReason(path: String): String? {
        val segments = path.split('/')
        val name = segments.last()
        val dirs = segments.dropLast(1)
        return when {
            name == "local.properties" -> "machine-local SDK path"
            "build" in dirs -> "build output"
            ".gradle" in dirs -> "Gradle cache"
            "captures" in dirs -> "Android Studio captures"
            name.endsWith(".jks") || name.endsWith(".keystore") || name.endsWith(".p12") -> "a signing keystore"
            name == "keystore.properties" -> "signing passwords"
            name == "google-services.json" -> "Firebase config, injected at build time"
            name.endsWith(".apk") || name.endsWith(".aab") -> "a built app, never committed"
            else -> null
        }
    }

    override fun population(repo: Repo): Int = repo.trackedFiles().size

    override fun findings(repo: Repo): List<Finding> = repo.trackedFiles().mapNotNull { path ->
        forbiddenReason(path)?.let { Finding(path, 1, "tracked by git: $it") }
    }
}

/**
 * Every module is built and tested. The Android reading of the iOS «Every unit test target runs
 * in CI» step: a hard-coded task list trades a silent inclusion for a silent EXCLUSION, so the
 * module list, the settings file and the task list CI runs are held against each other.
 *
 * - every directory with a `build.gradle.kts` (except `build-logic/`) is included in settings;
 * - CI's build job runs `scripts/check.sh`, and that script's task list runs every module's unit
 *   tests: root-level `testDebugUnitTest` for Android modules, `:<module>:test` (or root `test`)
 *   for JVM ones, because a root `testDebugUnitTest` does not exist in a JVM module and runs
 *   nothing there;
 * - every module with `src/test` declares a test dependency.
 */
object ModuleWiringGuard : FileGuard() {
    override val id = "module-wiring"
    override val rule = "Every module is included in settings, its unit tests are in scripts/check.sh, " +
        "CI runs that script, and a module with src/test declares a test framework"
    override val scope = listOf("**/build.gradle.kts", "settings.gradle.kts", CHECK_SCRIPT, CI)
    override val floor = MODULES_TODAY
    override val armedIn: String? = null

    private fun modules(repo: Repo): List<String> = repo.files(listOf("*/build.gradle.kts", "*/*/build.gradle.kts"))
        .map { it.removeSuffix("/build.gradle.kts") }
        .filterNot { it == "build-logic" || it.startsWith("build-logic/") }

    override fun population(repo: Repo): Int = modules(repo).size

    override fun check(path: String, text: String): List<Finding> = emptyList()

    override fun findings(repo: Repo): List<Finding> {
        val out = mutableListOf<Finding>()
        val settings = if (repo.exists("settings.gradle.kts")) repo.read("settings.gradle.kts") else ""
        val included = Regex("include\\(([^)]*)\\)").findAll(settings)
            .flatMap { Regex("\"(:[\\w:-]+)\"").findAll(it.groupValues[1]).map { m -> m.groupValues[1] } }
            .toSet()
        val tasks = checkScriptTasks(repo)
        val ci = if (repo.exists(CI)) repo.read(CI) else ""
        if (!Regex("(?m)^\\s*(-\\s*)?run:\\s*scripts/check\\.sh\\s*$").containsMatchIn(ci)) {
            out += Finding(CI, 1, "no CI step runs scripts/check.sh, so nothing guarantees every module is tested")
        }
        for (module in modules(repo)) {
            val gradlePath = ":" + module.replace('/', ':')
            if (gradlePath !in included) {
                out += Finding("settings.gradle.kts", 1, "$gradlePath has a build file but is not included")
            }
            if (repo.allFiles.any { it.startsWith("$module/src/test/") }) out += testFindings(repo, module, tasks)
        }
        return out
    }

    /** A module with src/test: it declares a test dependency, and check.sh runs its tests. */
    private fun testFindings(repo: Repo, module: String, tasks: Set<String>): List<Finding> {
        val out = mutableListOf<Finding>()
        val gradlePath = ":" + module.replace('/', ':')
        val build = repo.read("$module/build.gradle.kts")
        if (!build.contains("testImplementation(")) {
            out += Finding(
                "$module/build.gradle.kts",
                1,
                "$gradlePath has src/test but declares no test dependency",
            )
        }
        val android = build.contains("android.application") || build.contains("android.library")
        val runs = if (android) {
            "testDebugUnitTest" in tasks || "$gradlePath:testDebugUnitTest" in tasks
        } else {
            "test" in tasks || "$gradlePath:test" in tasks
        }
        if (!runs) {
            val wanted = if (android) "testDebugUnitTest" else "$gradlePath:test"
            out += Finding(CHECK_SCRIPT, 1, "$gradlePath's unit tests never run: add $wanted to GRADLE_TASKS")
        }
        return out
    }

    private fun checkScriptTasks(repo: Repo): Set<String> {
        val script = if (repo.exists(CHECK_SCRIPT)) repo.read(CHECK_SCRIPT) else ""
        val line = Regex("(?m)^GRADLE_TASKS=\\(([^)]*)\\)").find(script)?.groupValues?.get(1).orEmpty()
        return line.split(Regex("\\s+")).filter { it.isNotBlank() }.toSet()
    }

    private const val CI = ".github/workflows/ci.yml"

    /** app, core and guards. */
    private const val MODULES_TODAY = 3
    private const val CHECK_SCRIPT = "scripts/check.sh"
}

/**
 * Workflows are reproducible and cannot be switched off by a commit message:
 * - every `uses:` is pinned to a full 40-hex commit SHA with a `# vX` comment (a tag can move);
 * - every workflow declares `permissions:` at the top level (the default token is broader);
 * - `ci.yml` keeps the iOS concurrency expression, so a push to master is never cancelled;
 * - no workflow or script contains a skip-ci marker. A commit message is executable input:
 *   quoting the marker skips CI exactly as using it does (agri-saas, 2026-10-30). The markers
 *   are assembled at runtime so this file does not carry one.
 */
object WorkflowShapeGuard : FileGuard() {
    override val id = "workflow-shape"
    override val rule = "Actions pinned by SHA with a version comment, top-level permissions, the iOS " +
        "concurrency block in ci.yml, no skip-ci marker in a workflow or script"
    override val scope = listOf(".github/**", "scripts/**")
    override val floor = 2
    override val armedIn: String? = null

    const val CONCURRENCY_GROUP = "group: ci-\${{ github.workflow }}-\${{ github.ref }}"
    const val CONCURRENCY_CANCEL = "cancel-in-progress: \${{ github.event_name == 'pull_request' }}"

    val skipMarkers: List<String> =
        listOf("skip ci", "ci skip", "skip actions", "actions skip", "no ci").map { "[$it]" } +
            ("***" + "NO_CI" + "***")

    private val usesLine = Regex("(?m)^\\s*-?\\s*uses:\\s*([^\\s#]+)[ \\t]*(#[^\\n]*)?$")
    private val pinned = Regex("^[\\w.-]+/[\\w./-]+@[0-9a-f]{40}$")
    private val versionComment = Regex("^#\\s*v\\d")

    private fun isWorkflow(path: String) =
        path.startsWith(".github/workflows/") && (path.endsWith(".yml") || path.endsWith(".yaml"))

    override fun population(repo: Repo): Int = scoped(repo).count(::isWorkflow)

    override fun check(path: String, text: String): List<Finding> {
        val out = mutableListOf<Finding>()
        val lower = text.lowercase()
        for (marker in skipMarkers) {
            var at = lower.indexOf(marker.lowercase())
            while (at >= 0) {
                out += Finding(path, SourceScanner.lineOf(text, at), "a skip-ci marker: it would switch CI off")
                at = lower.indexOf(marker.lowercase(), at + 1)
            }
        }
        if (!isWorkflow(path)) return out
        for (m in usesLine.findAll(text)) {
            val target = m.groupValues[1]
            if (target.startsWith("./")) continue
            val line = SourceScanner.lineOf(text, m.range.first)
            if (!pinned.matches(target)) {
                out += Finding(path, line, "$target is not pinned to a full commit SHA")
            } else if (!versionComment.containsMatchIn(m.groupValues[2])) {
                out += Finding(path, line, "$target has no `# vX.Y.Z` comment naming the pinned version")
            }
        }
        if (!Regex("(?m)^permissions:").containsMatchIn(text)) {
            out += Finding(path, 1, "no top-level permissions: block")
        }
        val concurrency = text.contains(CONCURRENCY_GROUP) && text.contains(CONCURRENCY_CANCEL)
        if (path == ".github/workflows/ci.yml" && !concurrency) {
            out += Finding(path, 1, "the iOS concurrency block is missing or changed")
        }
        return out
    }
}
