package bg.agrent.guards

/**
 * Kotlin source with the parts a rule must not read replaced by spaces, so every offset, and
 * therefore every line number, stays where it was in the original.
 *
 * - [code] drops comments AND blanks the contents of string and char literals. A rule that bans a
 *   CALL (`SimpleDateFormat(`, `Scaffold(`) reads this, so a comment that names the call, or a
 *   string that happens to contain it, is not a finding.
 * - [withoutComments] drops comments only. A rule that looks FOR a literal (`"/api/t/`, the
 *   interpunct) reads this.
 *
 * It mirrors the iOS shared stripper (`SignOutHygieneTests.code()`), with Kotlin's grammar:
 * block comments NEST (`/* a /* b */ c */`), `"""` raw strings have no escapes, and a string
 * template `${ … }` is CODE, which may itself hold braces and strings. The comment stripper in
 * the pre-reset tree (`cbf7a03`) did not nest; the nested case in SourceScannerTest is that trap.
 */
object SourceScanner {

    fun code(source: String): String = Pass(source, blankStrings = true).run()

    fun withoutComments(source: String): String = Pass(source, blankStrings = false).run()

    /** 1-based line of [offset] in [text]. */
    fun lineOf(text: String, offset: Int): Int {
        var line = 1
        for (i in 0 until minOf(offset, text.length)) if (text[i] == '\n') line++
        return line
    }

    /** XML with `<!-- … -->` comments blanked, line-preserving. */
    fun xmlWithoutComments(source: String): String {
        val out = StringBuilder(source)
        var i = source.indexOf(XML_OPEN)
        while (i >= 0) {
            val close = source.indexOf(XML_CLOSE, i + XML_OPEN.length)
            val end = if (close < 0) source.length else close + XML_CLOSE.length
            for (k in i until end) if (out[k] != '\n') out.setCharAt(k, ' ')
            i = source.indexOf(XML_OPEN, end)
        }
        return out.toString()
    }

    // A lexer's dispatch is one branch per token kind and one helper per literal kind; splitting it
    // further would scatter the grammar this file exists to keep in one readable place.
    @Suppress("TooManyFunctions")
    private class Pass(private val src: String, private val blankStrings: Boolean) {
        private val out = StringBuilder(src)
        private var i = 0

        fun run(): String {
            code(insideTemplate = false)
            return out.toString()
        }

        private fun at(k: Int): Char? = src.getOrNull(i + k)

        private fun blank(from: Int, to: Int) {
            for (k in from until minOf(to, src.length)) if (src[k] != '\n') out.setCharAt(k, ' ')
        }

        private fun blankLiteral(from: Int, to: Int) {
            if (blankStrings) blank(from, to)
        }

        /** Code until EOF, or until the `}` that closes a `${` template when [insideTemplate]. */
        @Suppress("CyclomaticComplexMethod")
        private fun code(insideTemplate: Boolean) {
            var depth = 0
            while (i < src.length) {
                val c = src[i]
                when {
                    c == '/' && at(1) == '/' -> lineComment()
                    c == '/' && at(1) == '*' -> blockComment()
                    c == '"' && at(1) == '"' && at(2) == '"' -> rawString()
                    c == '"' -> string()
                    c == '\'' -> charLiteral()
                    c == '`' -> backtickName()
                    c == '{' -> { depth++; i++ }
                    c == '}' -> {
                        if (insideTemplate && depth == 0) return
                        depth--
                        i++
                    }
                    else -> i++
                }
            }
        }

        private fun lineComment() {
            val start = i
            while (i < src.length && src[i] != '\n') i++
            blank(start, i)
        }

        /** Kotlin block comments nest: `/* a /* b */ c */` is one comment. */
        private fun blockComment() {
            val start = i
            var depth = 0
            while (i < src.length) {
                if (src[i] == '/' && at(1) == '*') {
                    depth++
                    i += 2
                } else if (src[i] == '*' && at(1) == '/') {
                    depth--
                    i += 2
                    if (depth == 0) break
                } else {
                    i++
                }
            }
            blank(start, i)
        }

        /** `"…"`: escapes, `$name` and `${ … }` templates; ends at the quote or the line. */
        private fun string() {
            i++ // opening quote
            var run = i
            while (i < src.length && src[i] != '\n') {
                val c = src[i]
                when {
                    c == '"' -> {
                        blankLiteral(run, i)
                        i++
                        return
                    }
                    c == '\\' -> i += 2
                    c == '$' && at(1) == '{' -> {
                        blankLiteral(run, i)
                        template()
                        run = i
                    }
                    c == '$' && at(1)?.isJavaIdentifierStart() == true -> {
                        blankLiteral(run, i)
                        i++
                        while (i < src.length && src[i].isJavaIdentifierPart()) i++
                        run = i
                    }
                    else -> i++
                }
            }
            blankLiteral(run, minOf(i, src.length))
        }

        /**
         * `"""…"""`: no escapes, templates allowed. A run of four or more closing quotes keeps the
         * extra ones as content, as the compiler does.
         */
        private fun rawString() {
            i += QUOTES
            var run = i
            while (i < src.length) {
                val c = src[i]
                if (c == '"' && at(1) == '"' && at(2) == '"') {
                    var end = i + QUOTES
                    while (end < src.length && src[end] == '"') end++
                    blankLiteral(run, end - QUOTES)
                    i = end
                    return
                }
                if (c == '$' && at(1) == '{') {
                    blankLiteral(run, i)
                    template()
                    run = i
                } else {
                    i++
                }
            }
            blankLiteral(run, i)
        }

        /** `${ … }`: the expression is code, kept whole, including its own strings' quotes. */
        private fun template() {
            i += 2
            code(insideTemplate = true)
            if (i < src.length) i++ // the closing brace
        }

        /** `'x'`, `'\n'`, `'é'`, `'"'`: the content is blanked so a `'"'` opens nothing. */
        private fun charLiteral() {
            val start = i + 1
            i++
            i += when {
                at(0) == '\\' && at(1) == 'u' -> UNICODE_ESCAPE_LENGTH
                at(0) == '\\' -> 2
                else -> 1
            }
            if (at(0) == '\'') {
                blankLiteral(start, i)
                i++
            }
        }

        /** `` `a name` ``: an identifier, never a string, whatever it contains. */
        private fun backtickName() {
            i++
            while (i < src.length && src[i] != '`' && src[i] != '\n') i++
            if (i < src.length && src[i] == '`') i++
        }
    }

    private const val UNICODE_ESCAPE_LENGTH = 6
    private const val QUOTES = 3
    private const val XML_OPEN = "<!--"
    private const val XML_CLOSE = "-->"
}
