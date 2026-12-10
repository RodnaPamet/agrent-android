package bg.agrent.app

import android.content.Context
import java.io.File
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/**
 * Bulgarian only, whatever the phone's language. The owner's phones report English-language
 * locales (iOS measured en_BG), so the en cases are the real ones.
 */
@RunWith(AndroidJUnit4::class)
class LocaleConfigTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun theLocaleConfigListsOnlyBulgarian() {
        val locales = mutableListOf<String>()
        context.resources.getXml(R.xml.locales_config).use { parser ->
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG && parser.name == "locale") {
                    locales += parser.getAttributeValue("http://schemas.android.com/apk/res/android", "name")
                }
            }
        }
        assertEquals(listOf("bg"), locales)
    }

    /**
     * The build's localeFilters strips any other language from the APK, so a stray values-en
     * would never reach a phone and the runtime cases below could not see it. This catches the
     * file itself: no resource folder may carry a language qualifier.
     */
    @Test
    fun noResourceFolderCarriesALanguage() {
        val res = File("src/main/res")
        assertTrue("expected to run from the :app module directory", res.isDirectory)
        val language = Regex("""^[a-z]+-(([a-z]{2,3})(-r[A-Z]{2})?|b\+.+)(-.*)?$""")
        val qualifiers = setOf("night", "notnight", "land", "port", "ldrtl", "ldltr", "anydpi", "nodpi")
        val offenders = res.listFiles().orEmpty().map { it.name }.filter { name ->
            val match = language.find(name) ?: return@filter false
            match.groupValues[2] !in qualifiers && !match.groupValues[2].matches(Regex("""v\d+|[hw]\d+dp|sw\d+dp"""))
        }
        assertEquals("resource folders with a language qualifier", emptyList<String>(), offenders)
    }

    @Test
    @Config(qualifiers = "en-rUS")
    fun anAmericanPhoneStillReadsBulgarian() {
        assertTrue(context.getString(R.string.version_label, "0.1.0").startsWith("Версия"))
    }

    @Test
    @Config(qualifiers = "en-rBG")
    fun anEnglishBulgarianPhoneStillReadsBulgarian() {
        assertTrue(context.getString(R.string.version_label, "0.1.0").startsWith("Версия"))
    }
}
