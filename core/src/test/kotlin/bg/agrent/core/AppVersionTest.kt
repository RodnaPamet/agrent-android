package bg.agrent.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Mirrors agrent-ios Tests/AppVersionTests.swift. */
class AppVersionTest {
    @Test
    fun theBuildIsNamedAsThePlayTrackNamesIt() {
        assertEquals("0.1.0 (12.1)", AppVersion.text("0.1.0", 1201))
        assertEquals("1.2.3 (345.12)", AppVersion.text("1.2.3", 34512))
    }

    @Test
    fun aLocalBuildShowsTheVersionAlone() {
        assertEquals("0.1.0", AppVersion.text("0.1.0", 1))
        assertEquals("0.1.0", AppVersion.text(" 0.1.0 ", 99))
    }

    @Test
    fun noVersionIsNoRow() {
        assertNull(AppVersion.text("", 1201))
        assertNull(AppVersion.text(" ", 1201))
        assertNull(AppVersion.text(null, 1201))
    }

    @Test
    fun theClientHeaderCarriesMajorAndMinor() {
        assertEquals("0.1", AppVersion.clientMajorMinor("0.1.0"))
        assertEquals("1.12", AppVersion.clientMajorMinor("1.12.3"))
    }

    @Test
    fun aNameThatIsNotThreePartsThrows() {
        assertThrows<IllegalArgumentException> { AppVersion.clientMajorMinor("1.2") }
        assertThrows<IllegalArgumentException> { AppVersion.clientMajorMinor("1.2.x") }
        assertThrows<IllegalArgumentException> { AppVersion.clientMajorMinor("1..3") }
    }
}
