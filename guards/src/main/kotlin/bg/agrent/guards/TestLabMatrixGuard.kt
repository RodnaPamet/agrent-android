package bg.agrent.guards

/**
 * The Firebase Test Lab lane (P0.2c) keeps the shape that makes it safe and meaningful.
 *
 * The device list: API levels exactly {29, 33, 35} (decision 15), minSdk among them, one
 * `model=…,version=…` per line. The workflow: reads that list and nothing else for devices, has no
 * `pull_request` trigger (quota, and a key next to a stranger's code), declares the `ref` and
 * `prove_red` inputs, refuses a ref that is not a branch, and writes the key only AFTER the Gradle
 * build, so branch code never runs while the credential is on disk. Once the Play upload workflow
 * (P0.3a) exists, the two push path filters must be equal: a merge that ships an app build must
 * also run the device smoke.
 *
 * YAML comments are dropped before matching, because the workflow's own comments have to name
 * what it refuses.
 */
object TestLabMatrixGuard : Guard {
    override val id = "test-lab-matrix"
    override val rule = "The Test Lab device list is exactly API 29, 33 and 35, and test-lab.yml reads only it, " +
        "never triggers on pull_request, takes ref and prove_red, refuses a non-branch ref and builds before " +
        "writing the key"
    const val DEVICES = ".github/testlab-devices.txt"
    const val WORKFLOW = ".github/workflows/test-lab.yml"
    const val PLAY_WORKFLOW = ".github/workflows/play-internal.yml"
    const val APP_BUILD = "app/build.gradle.kts"
    override val scope = listOf(DEVICES, WORKFLOW, PLAY_WORKFLOW, APP_BUILD)
    override val floor = 2
    override val allowlist: Map<String, String> = emptyMap()
    override val armedIn: String? = null

    /** Decision 15: minSdk, a mid-life level, and the newest level Test Lab offered at planning. */
    private const val API_MIN_SDK = 29
    private const val API_MIDDLE = 33
    private const val API_NEWEST = 35
    val API_LEVELS = setOf(API_MIN_SDK, API_MIDDLE, API_NEWEST)

    override fun population(repo: Repo): Int = listOf(DEVICES, WORKFLOW).count(repo::exists)

    override fun findings(repo: Repo): List<Finding> {
        val out = mutableListOf<Finding>()
        for (required in listOf(DEVICES, WORKFLOW, APP_BUILD)) {
            if (!repo.exists(required)) out += Finding(required, 0, "missing: the Test Lab lane needs it")
        }
        if (out.isNotEmpty()) return out
        out += deviceFindings(repo.read(DEVICES), minSdk(repo.read(APP_BUILD)))
        val workflow = WorkflowYaml.withoutYamlComments(repo.read(WORKFLOW))
        out += workflowFindings(workflow)
        if (repo.exists(PLAY_WORKFLOW)) {
            val ours = WorkflowYaml.pushPaths(workflow)
            val play = WorkflowYaml.pushPaths(WorkflowYaml.withoutYamlComments(repo.read(PLAY_WORKFLOW)))
            if (ours != play) {
                out += Finding(WORKFLOW, 1, "push paths $ours differ from $PLAY_WORKFLOW's $play")
            }
        }
        return out
    }

    private fun minSdk(build: String): Int? =
        Regex("""\bminSdk\s*=\s*(\d+)""").find(build)?.groupValues?.get(1)?.toInt()

    private fun deviceFindings(text: String, minSdk: Int?): List<Finding> {
        val out = mutableListOf<Finding>()
        val versions = mutableSetOf<Int>()
        text.lines().forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            val keys = line.split(',').associate { part ->
                part.substringBefore('=').trim() to part.substringAfter('=', "").trim()
            }
            val version = keys["version"]?.toIntOrNull()
            if (keys["model"].isNullOrEmpty() || version == null) {
                out += Finding(DEVICES, index + 1, "a device line needs model=… and a numeric version=…")
            } else {
                versions += version
            }
        }
        if (versions != API_LEVELS) {
            val message = "API levels are ${versions.sorted()}, decision 15 says exactly ${API_LEVELS.sorted()}"
            out += Finding(DEVICES, 1, message)
        }
        if (minSdk == null) {
            out += Finding(APP_BUILD, 1, "no minSdk found to check the device list against")
        } else if (minSdk !in versions) {
            out += Finding(DEVICES, 1, "minSdk $minSdk is not among the Test Lab devices")
        }
        return out
    }

    private fun workflowFindings(text: String): List<Finding> =
        triggerFindings(text) + refAndDeviceFindings(text) + keyOrderFindings(text)

    private fun lineAt(text: String, offset: Int?): Int = if (offset == null) 1 else SourceScanner.lineOf(text, offset)

    private fun triggerFindings(text: String): List<Finding> {
        val out = mutableListOf<Finding>()
        Regex("""\bpull_request(_target)?\b""").find(text)?.let {
            val message = "a pull_request trigger: Test Lab runs on master and on dispatch only"
            out += Finding(WORKFLOW, lineAt(text, it.range.first), message)
        }
        val dispatch = WorkflowYaml.block(text, "workflow_dispatch").orEmpty()
        for (input in listOf("ref", "prove_red")) {
            if (!Regex("""(?m)^\s+$input:\s*$""").containsMatchIn(dispatch)) {
                out += Finding(WORKFLOW, 1, "workflow_dispatch does not declare the `$input` input")
            }
        }
        return out
    }

    private fun refAndDeviceFindings(text: String): List<Finding> {
        val out = mutableListOf<Finding>()
        if (!text.contains("ls-remote --exit-code") || !text.contains("\"refs/heads/")) {
            val message = "the ref is not checked to be a branch (git ls-remote --exit-code … \"refs/heads/…\")"
            out += Finding(WORKFLOW, 1, message)
        }
        if (!text.contains(DEVICES)) {
            out += Finding(WORKFLOW, 1, "the devices do not come from $DEVICES")
        }
        Regex("""model=|--device-ids|--os-version-ids""").find(text)?.let {
            val message = "a device named in the workflow: devices come from $DEVICES only"
            out += Finding(WORKFLOW, lineAt(text, it.range.first), message)
        }
        return out
    }

    private fun keyOrderFindings(text: String): List<Finding> {
        val build = Regex("""assembleDebugAndroidTest""").findAll(text).lastOrNull()?.range?.first
        val key = text.indexOf("umask 077").takeIf { it >= 0 }
        return when {
            build == null -> listOf(Finding(WORKFLOW, 1, "no Gradle build of the test APK (assembleDebugAndroidTest)"))
            key == null -> listOf(Finding(WORKFLOW, 1, "the key is not written with umask 077"))
            key < build -> listOf(Finding(WORKFLOW, lineAt(text, key), "the key is written before the Gradle build"))
            else -> emptyList()
        }
    }
}

/** Just enough YAML reading for workflow guards: blocks by indentation, full-line comments dropped. */
internal object WorkflowYaml {
    /** The lines under a `key:` until the next line indented no deeper than the key. */
    fun block(text: String, key: String): String? {
        val lines = text.lines()
        val start = lines.indexOfFirst { it.trim() == "$key:" }
        if (start < 0) return null
        val indent = lines[start].indexOfFirst { !it.isWhitespace() }
        return lines.drop(start + 1)
            .takeWhile { it.isBlank() || it.indexOfFirst { c -> !c.isWhitespace() } > indent }
            .joinToString("\n")
    }

    fun pushPaths(text: String): List<String> {
        val paths = block(text, "push")?.let { block(it, "paths") } ?: return emptyList()
        return paths.lines()
            .map { it.trim().removePrefix("-").trim().trim('"', '\'') }
            .filter { it.isNotEmpty() }
            .sorted()
    }

    /** Full-line YAML comments removed (blank lines kept, so line numbers hold). */
    fun withoutYamlComments(text: String): String =
        text.lines().joinToString("\n") { if (it.trimStart().startsWith("#")) "" else it }
}
