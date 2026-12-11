package bg.agrent.guards

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.relativeTo
import kotlin.io.path.writeText

/** The checkout under test, and helpers to run a guard on synthetic or control trees. */
object GuardTesting {

    val repo: Repo by lazy { Repo.fromSystemProperty() }

    val controlsRoot: Path get() = repo.root.resolve("guards/src/test/resources/controls")

    /** A fresh temporary tree holding [files] (relative path → content). */
    fun tree(files: Map<String, String>, tracked: List<String>? = null): Repo {
        val root = Files.createTempDirectory("guard-tree")
        for ((path, body) in files) {
            val file = root.resolve(path)
            file.parent.createDirectories()
            file.writeText(body)
        }
        return Repo(root, tracked)
    }

    fun findings(guard: Guard, vararg files: Pair<String, String>): List<Finding> =
        guard.findings(tree(files.toMap()))

    /** The case directories under `<id>/bad` or `<id>/good`, by name. */
    fun cases(guard: Guard, kind: String): List<Path> {
        val dir = controlsRoot.resolve(guard.id).resolve(kind)
        if (!dir.isDirectory()) return emptyList()
        return dir.listDirectoryEntries().filter { it.isDirectory() }.sortedBy { it.name }
    }

    /**
     * A control case copied to a temp tree, with the `.txt` suffix every control file carries
     * removed (so nothing compiles or scans the controls as source). A `TRACKED.txt` file is the
     * `git ls-files` list for the case rather than a file in it.
     */
    fun controlRepo(case: Path): Repo {
        val files = Files.walk(case).use { walk ->
            walk.filter { it.isRegularFile() }.toList()
        }
        val tracked = files.firstOrNull { it.name == "TRACKED.txt" }?.readText()?.lines()?.filter { it.isNotBlank() }
        val content = files.filter { it.name != "TRACKED.txt" }.associate {
            it.relativeTo(case).toString().replace('\\', '/').removeSuffix(".txt") to it.readText()
        }
        return tree(content, tracked)
    }

    fun describe(findings: List<Finding>): String = findings.joinToString("\n") { "  $it" }
}
