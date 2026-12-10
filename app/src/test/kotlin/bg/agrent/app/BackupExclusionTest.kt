package bg.agrent.app

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.xmlpull.v1.XmlPullParser

/** Nothing leaves the phone by backup or device transfer. See the manifest for why. */
@RunWith(AndroidJUnit4::class)
class BackupExclusionTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val allDomains = setOf("root", "file", "database", "sharedpref", "external")

    @Test
    fun backupIsOff() {
        assertEquals(0, context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test
    fun cloudBackupAndDeviceTransferExcludeEveryDomain() {
        val excluded = excludedDomainsBySection(R.xml.data_extraction_rules)
        for (section in listOf("cloud-backup", "device-transfer")) {
            val missing = allDomains - excluded[section].orEmpty()
            assertTrue("$section does not exclude $missing", missing.isEmpty())
        }
    }

    @Test
    fun theOldBackupRulesExcludeEveryDomain() {
        val missing = allDomains - excludedDomainsBySection(R.xml.backup_rules)["full-backup-content"].orEmpty()
        assertTrue("full-backup-content does not exclude $missing", missing.isEmpty())
    }

    /** section name → the domains excluded inside it. */
    private fun excludedDomainsBySection(xmlId: Int): Map<String, Set<String>> {
        val result = mutableMapOf<String, MutableSet<String>>()
        var section: String? = null
        context.resources.getXml(xmlId).use { parser ->
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType != XmlPullParser.START_TAG) continue
                when (parser.name) {
                    "cloud-backup", "device-transfer", "full-backup-content" -> section = parser.name
                    "exclude" -> {
                        val domain = parser.getAttributeValue(null, "domain")
                        result.getOrPut(checkNotNull(section)) { mutableSetOf() }.add(domain)
                    }
                }
            }
        }
        return result
    }
}
