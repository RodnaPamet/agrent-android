package bg.agrent.guards

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * The stripper every source guard reads through. Breaks that prove it can fail: make block comments
 * non-nesting (the `cbf7a03` stripper): the nested case keeps the text after the inner close; stop treating `${…}` as
 * code: the template case blanks `f(`; read `'"'` as a quote: the char case loses `Scaffold(`.
 */
class SourceScannerTest {

    private fun code(s: String) = SourceScanner.code(s)

    @Test
    fun nestedBlockCommentsAreOneComment() {
        val src = "/* a /* b */ c */ x"
        assertEquals("x", code(src).trim())
        assertEquals(src.length, code(src).length)
    }

    @Test
    fun kdocAndLineCommentsAreGone() {
        assertEquals("", code("// \"/api/x\"").trim())
        assertEquals("val y = 1", code("/** Scaffold( in KDoc */val y = 1").trim())
    }

    @Test
    fun anEscapedQuoteDoesNotEndTheString() {
        assertEquals("\"    \"", code("\"a\\\"b\""))
    }

    @Test
    fun rawStringsAreBlanked() {
        val src = "\"\"\"raw \"/api\" \"\"\""
        assertEquals("\"\"\"" + " ".repeat(11) + "\"\"\"", code(src))
    }

    @Test
    fun aTemplateIsCodeAndItsStringsAreBlanked() {
        assertEquals("\"\${f(\" \")}  \"", code("\"\${f(\"q\")}/x\""))
        assertEquals("\"\$name \"", code("\"\$name!\""))
    }

    @Test
    fun aQuoteInACharLiteralOpensNothing() {
        val out = code("val c = '\"'; Scaffold(")
        assertTrue(out.contains("Scaffold("), out)
        assertFalse(out.contains("'\"'"), out)
    }

    @Test
    fun lineNumbersArePreserved() {
        val src = "/* one\n two */\nval s = \"a\"\n\"\"\"x\ny\"\"\"\nSimpleDateFormat("
        val out = code(src)
        assertEquals(src.lines().size, out.lines().size)
        assertEquals(6, SourceScanner.lineOf(out, out.indexOf("SimpleDateFormat")))
    }

    @Test
    fun withoutCommentsKeepsTheStrings() {
        val out = SourceScanner.withoutComments("// \"/api/t/x\"\nval s = \"/api/t/y\"")
        assertFalse(out.contains("/api/t/x"))
        assertTrue(out.contains("\"/api/t/y\""))
    }

    @Test
    fun xmlCommentsAreBlanked() {
        val out = SourceScanner.xmlWithoutComments("<a>\n<!-- &#183;\n -->b</a>")
        assertFalse(out.contains("&#183;"))
        assertEquals(3, out.lines().size)
    }
}
