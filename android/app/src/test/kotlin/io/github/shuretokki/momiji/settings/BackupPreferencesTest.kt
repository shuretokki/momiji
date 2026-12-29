package io.github.shuretokki.momiji.settings

import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.appearance.Mode
import io.github.shuretokki.momiji.appearance.Typeface
import io.github.shuretokki.momiji.library.CheckRate
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.encodeBackup
import io.github.shuretokki.momiji.library.readLibraryBackup
import io.github.shuretokki.momiji.reader.CustomPage
import io.github.shuretokki.momiji.reader.ReaderSettings
import io.github.shuretokki.momiji.reader.comic.ComicSettings
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupPreferencesTest {
    private val appearance = Appearance(
        mode = Mode.Dark,
        textPercent = 115,
        font = Typeface.Libron
    )
    private val reader = ReaderSettings(
        textSizeSp = 24,
        comic = ComicSettings(widthPercent = 75),
        custom = CustomPage(hueDeg = 120),
        knowsControls = true
    )

    @Test
    fun fromImport_keepsSettingsWithoutOptIn() {
        val prefs = encodeBackupPreferences(
            appearance,
            reader,
            CheckRate.Off,
            LauncherIcon.Depth
        )
        val bytes = NovelShelf().encodeBackup(settings = prefs)
        val doc = readLibraryBackup(bytes.inputStream())
        assertNull(BackupPreferences.fromImport(doc.settings, false))
    }

    @Test
    fun fromImport_roundTripsPortableSettings() {
        val prefs = encodeBackupPreferences(
            Appearance(),
            ReaderSettings(),
            CheckRate.Off,
            LauncherIcon.Depth
        )
        val bytes = NovelShelf().encodeBackup(settings = prefs)
        val doc = readLibraryBackup(bytes.inputStream())
        assertEquals(3, doc.version)
        assertEquals(
            setOf("appearance", "reader", "checks", "launcherIcon"),
            prefs.keys
        )
        assertNull(prefs.getValue("reader").jsonObject["knowsControls"])
        val saved = checkNotNull(
            BackupPreferences.fromImport(doc.settings, true)
        )
        assertEquals(Appearance(), saved.mergeAppearance(appearance))
        assertEquals(
            ReaderSettings(knowsControls = true),
            saved.mergeReader(reader)
        )
        assertEquals(CheckRate.Off, saved.checks)
        assertEquals(LauncherIcon.Depth, saved.icon)
    }

    @Test
    fun fromImport_skipsOlderBackupsWithoutSettings() {
        for (ver in 1..2) {
            val raw = """
                {"format":"momiji-library","version":$ver,"novels":[]}
            """.trimIndent()
            val doc = readLibraryBackup(raw.byteInputStream())
            assertNull(doc.settings)
            assertNull(BackupPreferences.fromImport(doc.settings, true))
        }
    }

    @Test
    fun fromImport_keepsInvalidAndMissingFields() {
        val raw = """
            {"format":"momiji-library","version":3,"novels":[],
             "settings":{
               "appearance":{"mode":"Future","textPercent":500,
                 "lessMotion":true,"future":1},
               "reader":{"textSizeSp":"20","font":"Future",
                 "fullScreen":false,"knowsControls":false,
                 "comic":{"widthPercent":2,"gapDp":8},
                 "custom":{"hueDeg":500,"strengthPercent":65}},
               "checks":"Weekly","launcherIcon":42}}
        """.trimIndent()
        val doc = readLibraryBackup(raw.byteInputStream())
        val prefs = checkNotNull(
            BackupPreferences.fromImport(doc.settings, true)
        )
        assertEquals(
            appearance.copy(lessMotion = true),
            prefs.mergeAppearance(appearance)
        )
        assertEquals(
            reader.copy(
                fullScreen = false,
                comic = reader.comic.copy(gapDp = 8),
                custom = reader.custom.copy(strengthPercent = 65)
            ),
            prefs.mergeReader(reader)
        )
        assertNull(prefs.checks)
        assertNull(prefs.icon)
    }

    @Test
    fun fromImport_skipsMalformedSettingsSection() {
        val raw = """
            {"format":"momiji-library","version":3,"novels":[],
             "settings":[]}
        """.trimIndent()
        val doc = readLibraryBackup(raw.byteInputStream())
        assertNull(BackupPreferences.fromImport(doc.settings, true))
    }
}
