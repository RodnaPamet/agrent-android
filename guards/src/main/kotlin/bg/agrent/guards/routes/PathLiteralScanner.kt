package bg.agrent.guards.routes

/**
 * Kotlin string literals out of source text, with enough of the grammar to find paths. The port of
 * the scanner in `agrent-ios/Tests/RouteContractTests.swift`, for Kotlin's syntax:
 *
 * - skips `//` and nested `/* */` comments, `"""` raw strings (no path is written that way) and
 *   char literals;
 * - keeps `$name` and `${ … }` templates as one part each (nested braces and strings included);
 * - joins `"a" + "b"` into one literal, across lines, which is how a long path gets wrapped.
 */
object PathLiteralScanner {

    sealed interface Part {
        data class Text(val text: String) : Part
        data class Template(val expression: String) : Part
    }

    data class Literal(val line: Int, val parts: List<Part>) {
        val hasTemplate: Boolean get() = parts.any { it is Part.Template }

        /** The literal as Kotlin would spell it, templates always in `${…}` form. */
        val rendered: String
            get() = parts.joinToString("") {
                when (it) {
                    is Part.Text -> it.text
                    is Part.Template -> "\${${it.expression}}"
                }
            }

        /** The plain text when there is no template, else null. */
        val plainText: String? get() = if (hasTemplate) null else rendered
    }

    enum class Kind {
        /** Starts `/api/`. */
        ANCHORED,

        /** `"$base/…"`: a template, then a path. */
        LEADING_TEMPLATE,

        /** `"/word…"`: a path fragment joined to something else at runtime. */
        FRAGMENT,
    }

    /** What kind of path [parts] is, or null when it is not path-shaped (`"$n of $m"`). */
    fun kind(parts: List<Part>): Kind? = when (val first = parts.firstOrNull()) {
        null -> null
        is Part.Text -> when {
            first.text.startsWith("/api/") -> Kind.ANCHORED
            first.text.startsWith("/") && startsWord(first.text.drop(1)) -> Kind.FRAGMENT
            else -> null
        }
        is Part.Template -> if (pathAfterTemplate(parts)) Kind.LEADING_TEMPLATE else null
    }

    private fun startsWord(s: String): Boolean = s.firstOrNull()?.let { it in 'a'..'z' } ?: false

    /** `"$base/word…"`, or `"$a/$b…"`: the text after the leading template starts a path. */
    private fun pathAfterTemplate(parts: List<Part>): Boolean {
        val next = (parts.getOrNull(1) as? Part.Text)?.text ?: return false
        val rest = next.removePrefix("/")
        return next.startsWith("/") && (startsWord(rest) || (rest.isEmpty() && parts.size > 2))
    }

    fun literals(source: String): List<Literal> = Reader(source).read()

    private const val TRIPLE = "\"\"\""

    // One helper per token kind: splitting the class further would scatter the grammar.
    @Suppress("TooManyFunctions")
    private class Reader(private val src: String) {
        private var i = 0
        private var line = 1
        private val out = mutableListOf<Literal>()

        private fun at(k: Int): Char? = src.getOrNull(i + k)

        private fun advance() {
            if (src[i] == '\n') line++
            i++
        }

        fun read(): List<Literal> {
            while (i < src.length) {
                when {
                    at(0) == '/' && at(1) == '/' -> while (i < src.length && src[i] != '\n') i++
                    at(0) == '/' && at(1) == '*' -> skipBlockComment()
                    tripleQuote(i) -> skipRawString()
                    at(0) == '\'' -> skipChar()
                    at(0) == '"' -> literal()
                    else -> advance()
                }
            }
            return out
        }

        private fun skipBlockComment() {
            var depth = 0
            while (i < src.length) {
                if (at(0) == '/' && at(1) == '*') {
                    depth++
                    i += 2
                } else if (at(0) == '*' && at(1) == '/') {
                    depth--
                    i += 2
                    if (depth == 0) return
                } else {
                    advance()
                }
            }
        }

        private fun tripleQuote(at: Int): Boolean = src.startsWith(TRIPLE, at)

        private fun skipRawString() {
            i += TRIPLE.length
            while (i < src.length && !tripleQuote(i)) advance()
            i += TRIPLE.length
            while (i < src.length && src[i] == '"') i++
        }

        private fun skipChar() {
            i++
            if (at(0) == '\\') i++
            i++
            if (at(0) == '\'') i++
        }

        private fun literal() {
            val start = line
            val parts = mutableListOf<Part>()
            if (!readOne(parts)) return
            // `"a" +\n    "b"`: one path written on two lines.
            var next = joinedQuote()
            while (next != null) {
                line += src.substring(i, next).count { it == '\n' }
                i = next
                next = if (readOne(parts)) joinedQuote() else null
            }
            out += Literal(start, merge(parts))
        }

        /** Where the next literal starts when `+ "…"` follows the one just read, else null. */
        private fun joinedQuote(): Int? {
            var j = i
            while (j < src.length && src[j].isWhitespace()) j++
            if (src.getOrNull(j) != '+') return null
            j++
            while (j < src.length && src[j].isWhitespace()) j++
            return j.takeIf { src.getOrNull(it) == '"' && !tripleQuote(it) }
        }

        /** `src[i]` is the opening quote. Appends the parts; false when unterminated. */
        @Suppress("CyclomaticComplexMethod", "ReturnCount")
        private fun readOne(parts: MutableList<Part>): Boolean {
            i++
            val text = StringBuilder()
            fun flush() {
                if (text.isNotEmpty()) parts += Part.Text(text.toString())
                text.clear()
            }
            while (i < src.length) {
                val c = src[i]
                when {
                    c == '\n' -> return false
                    c == '"' -> {
                        i++
                        flush()
                        return true
                    }
                    c == '\\' && at(1) != null -> {
                        text.append(
                            when (val e = src[i + 1]) {
                                'n' -> '\n'
                                't' -> '\t'
                                else -> e
                            },
                        )
                        i += 2
                    }
                    c == '$' && at(1) == '{' -> {
                        flush()
                        parts += Part.Template(template())
                    }
                    c == '$' && at(1)?.isJavaIdentifierStart() == true -> {
                        flush()
                        val from = ++i
                        while (i < src.length && src[i].isJavaIdentifierPart()) i++
                        parts += Part.Template(src.substring(from, i))
                    }
                    else -> {
                        text.append(c)
                        i++
                    }
                }
            }
            return false
        }

        /** `${ … }` from `i` (at `$`): the expression, with nested braces and strings kept whole. */
        @Suppress("ReturnCount")
        private fun template(): String {
            i += 2
            val from = i
            var depth = 0
            while (i < src.length) {
                val c = src[i]
                when {
                    c == '"' -> skipStringInTemplate()
                    c == '{' -> { depth++; i++ }
                    c == '}' && depth == 0 -> {
                        val expression = src.substring(from, i)
                        i++
                        return expression
                    }
                    c == '}' -> { depth--; i++ }
                    c == '\n' -> return src.substring(from, i)
                    else -> i++
                }
            }
            return src.substring(from)
        }

        private fun skipStringInTemplate() {
            i++
            while (i < src.length && src[i] != '"' && src[i] != '\n') {
                if (src[i] == '\\') i++
                i++
            }
            if (i < src.length && src[i] == '"') i++
        }

        private fun merge(parts: List<Part>): List<Part> {
            val merged = mutableListOf<Part>()
            for (p in parts) {
                val last = merged.lastOrNull()
                if (p is Part.Text && last is Part.Text) {
                    merged[merged.size - 1] = Part.Text(last.text + p.text)
                } else {
                    merged += p
                }
            }
            return merged
        }
    }
}
