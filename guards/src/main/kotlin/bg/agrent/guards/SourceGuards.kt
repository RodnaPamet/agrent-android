package bg.agrent.guards

import bg.agrent.guards.routes.PathLiteralScanner

/** A guard over shipped Kotlin that bans each of [patterns] in the comment- and string-free code. */
abstract class BannedCallGuard : ShippedKotlinGuard() {
    protected abstract val patterns: List<Pair<Regex, String>>

    override fun check(path: String, text: String): List<Finding> {
        val code = SourceScanner.code(text)
        return patterns.flatMap { (pattern, message) -> matchFindings(path, code, pattern, message) }
    }
}

/** `a.b` with any whitespace around the dot, so a call split across two lines is still seen. */
private fun dotted(vararg names: String): String = names.joinToString("\\s*\\.\\s*")

/**
 * Dates are Bulgarian by declaration, not by what the device reports. Measured on iOS: a phone in
 * en_BG printed "11 September 2026" on one screen and «21 септември» two tabs away. Every date
 * form lives in BgDate (P3.2; P2.4 seeds it), which is this guard's allowlist once it exists.
 */
object DatesGuard : BannedCallGuard() {
    override val id = "dates"
    override val rule = "Format and parse dates only through BgDate: no localized formatter, " +
        "SimpleDateFormat, DateFormat, DateUtils, Locale.getDefault() or Locale.current"
    override val armedIn = "P3.2"
    override val patterns = listOf(
        Regex("\\b${dotted("DateTimeFormatter", "ofLocalized")}\\w*") to "a device-locale DateTimeFormatter",
        Regex("\\bSimpleDateFormat\\b") to "SimpleDateFormat",
        Regex("\\b${dotted("DateFormat", "get")}\\w*Instance\\b") to "java.text.DateFormat instance",
        Regex(dotted("android", "text", "format", "DateFormat") + "\\b") to "android.text.format.DateFormat",
        Regex("\\b${dotted("DateUtils", "format")}\\w*") to "DateUtils formatting",
        Regex("\\b${dotted("Locale", "getDefault")}\\s*\\(") to
            "Locale.getDefault(): the device's locale, not Bulgarian",
        Regex("\\b${dotted("Locale", "current")}\\b") to "Compose Locale.current: the device's locale, not Bulgarian",
    )
}

/**
 * A colour that means something is a measured pair, so it comes from the theme package (P3.1),
 * never from a raw value or a Material slot read at the call site. The iOS audit found 109 sites
 * of the system secondary colour at 3.44:1, each one a reasonable-looking line.
 */
object PaletteGuard : BannedCallGuard() {
    override val id = "palette"
    override val rule = "Colours come from the theme package: no Color(0x…), Color(red = …), " +
        "named Color constants, android.graphics.Color or MaterialTheme.colorScheme reads"
    override val armedIn = "P3.1"
    override val patterns = listOf(
        Regex("\\bColor\\s*\\(\\s*0[xX]") to "a raw Color(0x…) value",
        Regex("\\bColor\\s*\\(\\s*red\\s*=") to "a raw Color(red = …) value",
        Regex("\\b${dotted("Color", "")}(Red|Green|Blue|Black|White|Gray|LightGray|DarkGray|Cyan|Magenta|Yellow)\\b") to
            "a named Color constant",
        Regex(dotted("android", "graphics", "Color") + "\\s*\\.") to "android.graphics.Color",
        Regex("\\b${dotted("MaterialTheme", "colorScheme", "")}") to
            "a MaterialTheme.colorScheme read outside the theme",
    )
}

/**
 * Form and screen chrome are the house components, so every screen sits on the page token as every
 * iOS `Form` is a `PageForm` (`FormSurfaceTests.swift`). `PageScaffold(` does not match `Scaffold(`
 * because the word boundary needs a non-letter before the `S`.
 */
object FormSurfaceGuard : BannedCallGuard() {
    override val id = "form-surface"
    override val rule = "Scaffold( only in PageScaffold.kt and ModalBottomSheet( only in the house sheet"
    override val armedIn = "P3.3"
    override val patterns = listOf(
        Regex("\\bScaffold\\s*\\(") to "a bare Scaffold: use PageScaffold",
        Regex("\\bModalBottomSheet\\s*\\(") to "a bare ModalBottomSheet: use the house sheet",
    )
}

/** The port of `ListChromeTests.swift`: rows, fields, pickers and search are the house ones. */
object ListChromeGuard : BannedCallGuard() {
    override val id = "list-chrome"
    override val rule = "No raw TextField, ListItem, ExposedDropdownMenuBox, SearchBar or DatePicker " +
        "outside the house field, row, picker and date files"
    override val armedIn = "P3.4"
    override val patterns = listOf(
        Regex("\\b(TextField|OutlinedTextField|BasicTextField)\\s*\\(") to
            "a raw text field: use FieldRow, SearchField or ComposerField",
        Regex("\\bListItem\\s*\\(") to "a Material ListItem: use the house row",
        Regex("\\bExposedDropdownMenuBox\\s*\\(") to "a raw dropdown: use MenuPicker",
        Regex("\\b(SearchBar|DockedSearchBar)\\s*\\(") to "the system search bar: use SearchField",
        Regex("\\b(DatePicker|DatePickerDialog)\\s*\\(") to "a raw date picker: use the house date picker",
    )
}

/** «·» separates metadata in exactly one place, MetaSeparator (P3.2), in any of four spellings. */
object InterpunctGuard : ShippedKotlinGuard() {
    override val id = "interpunct"
    override val rule = "The interpunct (raw, \\u00B7, &#183; or &#xB7;) appears only in MetaSeparator.kt"
    override val scope = listOf("*/src/main/**/*.kt", "*/src/main/res/values*/strings.xml")
    override val armedIn = "P3.2"

    private val spellings = Regex("·|\\\\u00[bB]7|&#183;|&#[xX][bB]7;")

    override fun check(path: String, text: String): List<Finding> {
        val readable = if (path.endsWith(".xml")) {
            SourceScanner.xmlWithoutComments(text)
        } else {
            SourceScanner.withoutComments(text)
        }
        return matchFindings(path, readable, spellings, "an interpunct outside MetaSeparator")
    }
}

/** A commodity's name is rendered through CommodityName, never as the wire value. */
object CommodityNameGuard : ShippedKotlinGuard() {
    override val id = "commodity-name"
    override val rule = "A file that reads .commodity, .cropType or commodityCanonical (outside the wire " +
        "types) also names CommodityName"
    override val armedIn = "P3.2"
    override val allowlist = mapOf(
        "core/src/main/kotlin/bg/agrent/core/wire/" to "the wire types carry the raw value; they render nothing",
    )

    private val reads = Regex("\\.commodity|\\.cropType\\b|\\bcommodityCanonical\\b")
    private val names = Regex("\\bCommodityName\\b")

    override fun check(path: String, text: String): List<Finding> {
        val code = SourceScanner.code(text)
        val first = reads.find(code)
        return if (first == null || names.containsMatchIn(code)) {
            emptyList()
        } else {
            val line = SourceScanner.lineOf(code, first.range.first)
            listOf(Finding(path, line, "reads a commodity without CommodityName"))
        }
    }
}

/**
 * The farm in a path is chosen at runtime. A hard-coded slug is the defect agri-saas P4.3 removed on
 * iOS and the 2026-09-20 Android slice reintroduced: every farm path starts at FarmPath (P2.2).
 */
object FarmPathGuard : ShippedKotlinGuard() {
    override val id = "farm-path"
    override val rule = "\"/api/t/ appears only in FarmPath.kt; no TENANT_SLUG; " +
        "no string literal that is exactly agrent"
    override val armedIn = "P2.2"
    override val allowlist = mapOf(
        "net/src/main/kotlin/bg/agrent/net/route/FarmPath.kt" to "the one place a farm path is assembled (P2.2)",
    )

    override fun check(path: String, text: String): List<Finding> {
        val keep = SourceScanner.withoutComments(text)
        val code = SourceScanner.code(text)
        val slug = PathLiteralScanner.literals(text).filter { it.plainText == "agrent" }.map {
            Finding(path, it.line, "a literal \"agrent\": the farm is chosen at runtime, never pinned")
        }
        return matchFindings(path, keep, Regex("\"/api/t/"), "a farm path built outside FarmPath") +
            matchFindings(path, code, Regex("\\bTENANT_SLUG\\b"), "a pinned TENANT_SLUG") + slug
    }
}

/**
 * The completeness half of `RouteContractTests.swift`: every path-shaped literal the app ships is
 * produced by a builder that the route contract enumerates (P2.5). The enumeration is empty until
 * then, so ANY path-shaped literal is a finding today.
 */
object AppRoutesGuard : ShippedKotlinGuard() {
    override val id = "app-routes"
    override val rule = "Every path-shaped string literal in shipped code is produced by an enumerated route builder"
    override val armedIn = "P2.5"

    /** Path templates produced by the enumerated builders; P2.5 fills it. */
    val enumerated: Set<String> = emptySet()

    override fun check(path: String, text: String): List<Finding> =
        PathLiteralScanner.literals(text)
            .filter { PathLiteralScanner.kind(it.parts) != null && it.rendered !in enumerated }
            .map { Finding(path, it.line, "${it.rendered} is a path no enumerated builder produces") }
}
