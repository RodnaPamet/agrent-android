package bg.agrent.guards

import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.name
import kotlin.io.path.readBytes
import kotlin.io.path.relativeTo

/** One violation: where it is and which rule it breaks. */
data class Finding(val path: String, val line: Int, val message: String) {
    override fun toString(): String = "$path:$line: $message"
}

/**
 * A house rule as code.
 *
 * ARMED (`armedIn == null`): the population must reach [floor] (≥ 1), and every allowlisted path
 * must exist. UNARMED: the subject code arrives in a later subphase, so the floor may be 0 and an
 * allowlisted path may name a file that does not exist yet, but [armedIn] names the subphase that
 * arms it. Either way, every violation fails: arming adds only the floor and the existence check.
 * A rule that applies from the first commit cannot be broken while it waits to be armed.
 *
 * Controls live in `guards/src/test/resources/controls/<id>/{bad,good}/<case>/` and are checked by
 * GuardRegistryTest: every bad case must produce a finding and every good case none.
 */
interface Guard {
    val id: String
    val rule: String
    val scope: List<String>
    val floor: Int
    val allowlist: Map<String, String>
    val armedIn: String?

    /** How many things the guard read. A guard that reads nothing passes everything. */
    fun population(repo: Repo): Int

    fun findings(repo: Repo): List<Finding>
}

val Guard.armed: Boolean get() = armedIn == null

/** An allowlist key is a path, or a directory when it ends in `/`. */
fun Guard.isAllowlisted(path: String): Boolean =
    allowlist.keys.any { key -> if (key.endsWith("/")) path.startsWith(key) else path == key }

/**
 * The repository a guard reads: the real checkout, or a control case copied to a temp directory.
 * Paths are relative, with `/`.
 *
 * It walks the FILESYSTEM, not `git ls-files`, because `ls-files` cannot see a new file that is
 * not staged yet (agri-saas P9.2): a rule must catch the file being written, not the one already
 * committed. [trackedFiles] is the one exception, for the rule that is ABOUT tracked files.
 */
class Repo(val root: Path, private val tracked: List<String>? = null) {

    val allFiles: List<String> by lazy {
        Files.walk(root).use { walk ->
            walk.filter { it.isRegularFile() && !ignored(it) }
                .map { it.relativeTo(root).toString().replace('\\', '/') }
                .sorted()
                .toList()
        }
    }

    fun files(globs: List<String>): List<String> {
        val matchers = globs.map { FileSystems.getDefault().getPathMatcher("glob:$it") }
        return allFiles.filter { f -> matchers.any { it.matches(Path.of(f)) } }
    }

    fun exists(path: String): Boolean = Files.exists(root.resolve(path))

    fun read(path: String): String = String(root.resolve(path).readBytes(), Charsets.UTF_8)

    fun isBinary(path: String): Boolean = root.resolve(path).readBytes().contains(0.toByte())

    /** `git ls-files`, or the list a control case supplies. */
    fun trackedFiles(): List<String> = tracked ?: run {
        val process = ProcessBuilder("git", "ls-files", "-z")
            .directory(root.toFile())
            .redirectErrorStream(false)
            .start()
        val out = process.inputStream.readBytes().toString(Charsets.UTF_8)
        check(process.waitFor() == 0) { "git ls-files failed in $root" }
        out.split('\u0000').filter { it.isNotEmpty() }
    }

    /**
     * `.git` and every `build/` hold nothing a person wrote. `.gradle`, `.kotlin` and `.idea` are
     * tool state, ignored by git, which a local run has and a fresh checkout does not; reading
     * them would make a guard's verdict depend on what was built before it.
     */
    private fun ignored(file: Path): Boolean {
        var p: Path? = file.parent
        while (p != null && p != root) {
            if (p.isDirectory() && p.name in IGNORED_DIRS) return true
            p = p.parent
        }
        return false
    }

    companion object {
        val IGNORED_DIRS = setOf(".git", "build", ".gradle", ".kotlin", ".idea")

        fun fromSystemProperty(): Repo {
            val root = checkNotNull(System.getProperty("agrent.repoRoot")) {
                "agrent.repoRoot is not set: run the guards through Gradle (:guards:test)"
            }
            return Repo(Path.of(root))
        }
    }
}

/** Every match of [pattern] in [text] (an already-scanned copy of a file) as a finding. */
fun matchFindings(path: String, text: String, pattern: Regex, message: String): List<Finding> =
    pattern.findAll(text).map { Finding(path, SourceScanner.lineOf(text, it.range.first), message) }.toList()

/**
 * A guard over the files its [scope] globs select, minus its allowlist. The population counts
 * every file in scope, allowlisted or not, because it measures what the selection reached.
 */
abstract class FileGuard : Guard {
    override val floor: Int = 0
    override val allowlist: Map<String, String> = emptyMap()

    /** Paths in scope that the guard never reads, whatever the globs say. */
    open fun excluded(path: String): Boolean = false

    protected fun scoped(repo: Repo): List<String> = repo.files(scope).filterNot(::excluded)

    override fun population(repo: Repo): Int = scoped(repo).size

    override fun findings(repo: Repo): List<Finding> =
        scoped(repo).filterNot(::isAllowlisted).flatMap { check(it, repo.read(it)) }

    abstract fun check(path: String, text: String): List<Finding>
}

/**
 * A rule about code that ships: Kotlin under every module's `src/main`. The `guards` module is
 * excluded by construction. It ships nothing, and its own source has to spell the forms it bans.
 */
abstract class ShippedKotlinGuard : FileGuard() {
    override val scope: List<String> = listOf("*/src/main/**/*.kt")

    override fun excluded(path: String): Boolean = path.startsWith("guards/")
}
