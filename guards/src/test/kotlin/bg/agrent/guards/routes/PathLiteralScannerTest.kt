package bg.agrent.guards.routes

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * The scanner on a known input, so a regression shows here and not as a silently smaller scan
 * (`testTheScannerReadsWhatItClaimsTo`). Break that proves it can fail: stop joining `+` literals,
 * and the second path is found without its second half.
 */
class PathLiteralScannerTest {
    @Test
    fun theScannerReadsWhatItClaimsTo() {
        val src = listOf(
            "// \"/api/in/a/comment\"",
            "/* \"/api/in/a/block\" */",
            "val a = \"/api/one\"",
            "val b = \"/api/t/\$slug/x/\" +",
            "    \"\${seg(id)}/y\"",
            "val c = \"\$base/members/\${seg(f(\"q\"))}/z?k=\$v\"",
            "val d = \"\$n of \$m\"",
        ).joinToString("\n")
        val found = PathLiteralScanner.literals(src).filter { PathLiteralScanner.kind(it.parts) != null }
        assertEquals(
            listOf("/api/one", "/api/t/\${slug}/x/\${seg(id)}/y", "\${base}/members/\${seg(f(\"q\"))}/z?k=\${v}"),
            found.map { it.rendered },
        )
        assertEquals(listOf(3, 4, 6), found.map { it.line })
    }

    @Test
    fun theKindsAreTold() {
        fun kind(s: String) = PathLiteralScanner.kind(PathLiteralScanner.literals(s).single().parts)
        assertEquals(PathLiteralScanner.Kind.ANCHORED, kind("\"/api/x\""))
        assertEquals(PathLiteralScanner.Kind.LEADING_TEMPLATE, kind("\"\$base/x\""))
        assertEquals(PathLiteralScanner.Kind.FRAGMENT, kind("\"/journal\""))
        assertEquals(null, kind("\"\${scheme}://auth/callback\""))
    }
}
