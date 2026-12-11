package bg.agrent.guards

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The path a shipped Kotlin file sits at in these synthetic trees. */
private const val KT = "app/src/main/kotlin/bg/agrent/app/A.kt"

private fun found(guard: Guard, source: String, path: String = KT) = GuardTesting.findings(guard, path to source)

/** Unarmed until P3.2. Break that proves it can fail: drop the `\s*` around dots, and the split call passes. */
class DatesGuardTest {
    @Test
    fun eachBannedFormIsFoundIncludingASplitOne() {
        assertEquals(1, found(DatesGuard, "val f = SimpleDateFormat(\"d MMM\")").size)
        assertEquals(1, found(DatesGuard, "val l = Locale.getDefault()").size)
        assertEquals(1, found(DatesGuard, "val f = DateTimeFormatter\n    .ofLocalizedDate(FormatStyle.LONG)").size)
        assertEquals(1, found(DatesGuard, "val l = androidx.compose.ui.text.intl.Locale.current").size)
        assertEquals(1, found(DatesGuard, "val s = DateUtils.formatDateTime(c, t, 0)").size)
    }

    @Test
    fun aNameInACommentOrStringIsNotACall() {
        assertTrue(found(DatesGuard, "// SimpleDateFormat\nval s = \"Locale.getDefault()\"").isEmpty())
    }

    @Test
    fun aDateOutsideShippedCodeIsOutOfScope() {
        assertTrue(found(DatesGuard, "val f = SimpleDateFormat(\"d\")", "app/src/test/kotlin/A.kt").isEmpty())
    }
}

/**
 * Unarmed until P3.1. Break that proves it can fail: read the code with comments kept, and the
 * commented case fails.
 */
class PaletteGuardTest {
    @Test
    fun rawColoursAreFound() {
        assertEquals(1, found(PaletteGuard, "val c = Color(0xFF00FF00)").size)
        assertEquals(1, found(PaletteGuard, "val c = Color(red = 1f, green = 0f, blue = 0f)").size)
        assertEquals(1, found(PaletteGuard, "val c = Color.Red").size)
        assertEquals(1, found(PaletteGuard, "val c = MaterialTheme.colorScheme.primary").size)
        assertEquals(1, found(PaletteGuard, "val c = android.graphics.Color.RED").size)
    }

    @Test
    fun aCommentedOutColourIsNotAFinding() {
        assertTrue(found(PaletteGuard, "// Color.Red\nval c = AgrentTheme.colors.primary").isEmpty())
    }
}

/** Unarmed until P3.2. Break that proves it can fail: drop the `&#xB7;` alternative and that spelling passes. */
class InterpunctGuardTest {
    @Test
    fun eachSpellingIsFound() {
        assertEquals(1, found(InterpunctGuard, "val s = \"a · b\"").size)
        assertEquals(1, found(InterpunctGuard, "val s = \"a \\u00B7 b\"").size)
        val xml = "app/src/main/res/values/strings.xml"
        assertEquals(1, found(InterpunctGuard, "<resources><string name=\"a\">&#183;</string></resources>", xml).size)
        assertEquals(1, found(InterpunctGuard, "<resources><string name=\"a\">&#xb7;</string></resources>", xml).size)
    }

    @Test
    fun commentsAreNotRead() {
        assertTrue(found(InterpunctGuard, "// a · b\nval s = \"a\"").isEmpty())
    }
}

/** Unarmed until P3.2: the iOS co-occurrence rule. Break: drop the CommodityName check, and the good case fails. */
class CommodityNameGuardTest {
    @Test
    fun aRawCommodityNeedsCommodityName() {
        assertEquals(1, found(CommodityNameGuard, "fun label(lot: Lot) = lot.commodity").size)
        assertEquals(1, found(CommodityNameGuard, "fun label(c: Crop) = c.cropType").size)
        assertTrue(found(CommodityNameGuard, "fun label(lot: Lot) = CommodityName.of(lot.commodity)").isEmpty())
    }

    @Test
    fun theWireTypesAreExempt() {
        val wire = "core/src/main/kotlin/bg/agrent/core/wire/Lot.kt"
        assertTrue(found(CommodityNameGuard, "fun raw(lot: Lot) = lot.commodity", wire).isEmpty())
    }
}

/** Unarmed until P2.2. Break that proves it can fail: stop scanning literals, and the pinned slug passes. */
class FarmPathGuardTest {
    @Test
    fun aPinnedFarmIsFound() {
        val found = found(FarmPathGuard, "const val TENANT_SLUG = \"agrent\"")
        assertEquals(2, found.size, GuardTesting.describe(found)) // the name, and the literal
        assertEquals(1, found(FarmPathGuard, "val p = \"/api/t/\" + slug + \"/journal\"").size)
    }

    @Test
    fun theBrandNameIsNotAFarm() {
        assertTrue(found(FarmPathGuard, "val name = \"Agrent\"\nval pkg = \"bg.agrent.app\"\n// \"agrent\"").isEmpty())
    }
}

/**
 * Unarmed until P3.4; mirrors `ListChromeTests.swift`
 * (`testTheSectionMatchersSeeTheSystemOnesAndNotTheHouseOnes`, `testThePickerMatchersCountOnlyPickers`).
 * Break that proves it can fail: drop the leading `\b`, and `FieldRow(`… still passes but
 * `OutlinedTextField(` counts twice.
 */
class ListChromeGuardTest {
    @Test
    fun theMatchersSeeTheSystemControlsAndNotTheHouseOnes() {
        assertEquals(1, found(ListChromeGuard, "OutlinedTextField(value = v, onValueChange = {})").size)
        assertEquals(1, found(ListChromeGuard, "SearchBar(query = q)").size)
        assertEquals(1, found(ListChromeGuard, "ExposedDropdownMenuBox(expanded = e)").size)
        assertEquals(1, found(ListChromeGuard, "ListItem(headlineContent = {})").size)
        val house = "FieldRow(value = v)\nSearchField(q)\nMenuPicker(o)\nHouseListItem(x)"
        assertTrue(found(ListChromeGuard, house).isEmpty())
    }

    @Test
    fun thePickerMatchersCountOnlyPickers() {
        assertEquals(2, found(ListChromeGuard, "DatePicker(state = s)\nDatePickerDialog(onDismiss = {})").size)
        assertTrue(found(ListChromeGuard, "rememberDatePickerState()\nDatePickerPill(day)").isEmpty())
    }
}

/**
 * Unarmed until P3.3; mirrors `FormSurfaceTests.swift` (`testTheMatcherSeesABareFormAndNotAPageForm`).
 * Break that proves it can fail: read comments, and the commented Scaffold is found.
 */
class FormSurfaceGuardTest {
    @Test
    fun theMatcherSeesABareScaffoldAndNotAPageScaffold() {
        assertEquals(1, found(FormSurfaceGuard, "Scaffold(topBar = {}) { }").size)
        assertTrue(found(FormSurfaceGuard, "PageScaffold(title = t) { }\n// Scaffold(").isEmpty())
    }

    @Test
    fun aBareSheetIsFound() {
        assertEquals(1, found(FormSurfaceGuard, "ModalBottomSheet(onDismissRequest = {}) { }").size)
    }
}

/**
 * Unarmed until P2.5; mirrors `testEveryPathLiteralIsCoveredByTheEnumeration`. Today nothing calls the
 * API, so the enumeration is empty and any path-shaped literal is a finding.
 */
class AppRoutesGuardTest {
    @Test
    fun todayTheShippedCodeHasNoPathLiterals() {
        assertTrue(AppRoutesGuard.findings(GuardTesting.repo).isEmpty())
        assertTrue(AppRoutesGuard.enumerated.isEmpty())
    }

    @Test
    fun anyPathLiteralIsAFinding() {
        assertEquals(1, found(AppRoutesGuard, "fun journal(slug: String) = \"/api/t/\$slug/journal\"").size)
        assertEquals(1, found(AppRoutesGuard, "fun m(base: String) = \"\$base/members\"").size)
    }
}
