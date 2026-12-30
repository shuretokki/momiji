package io.github.shuretokki.momiji.settings

import io.github.shuretokki.momiji.library.CheckRate
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.encodeBackup
import io.github.shuretokki.momiji.library.readLibraryBackup
import io.github.shuretokki.momiji.seeded
import io.kotest.property.Arb
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.orNull
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

private val rateTexts = Arb.element(
    """"Off"""" to CheckRate.Off,
    """"Daily"""" to CheckRate.Daily,
    """"Weekly"""" to null,
    "7" to null
)

private val iconTexts = Arb.element(
    """"Depth"""" to LauncherIcon.Depth,
    """"Glass"""" to LauncherIcon.Glass,
    """"Future"""" to null,
    "42" to null
)

class BackupPreferencesPropertyTest {
    @Test
    fun exportThenImport_restoresEveryChoice(): Unit = runBlocking {
        val rates = Arb.enum<CheckRate>()
        val icons = Arb.enum<LauncherIcon>().orNull()
        val _ = checkAll(
            seeded,
            appearances,
            readers,
            rates,
            icons,
            appearances,
            readers
        ) { look, read, rate, icon, oldLook, oldRead ->
            val sent = encodeBackupPreferences(look, read, rate, icon)
            val bytes = NovelShelf().encodeBackup(settings = sent)
            val got = opted(bytes.decodeToString())
            assertEquals(look, got.mergeAppearance(oldLook))
            assertEquals(
                read.copy(knowsControls = oldRead.knowsControls),
                got.mergeReader(oldRead)
            )
            assertEquals(rate, got.checks)
            assertEquals(icon, got.icon)
        }
    }

    @Test
    fun import_takesValidFieldsAndKeepsTheRest(): Unit = runBlocking {
        val _ = checkAll(
            seeded,
            hostileAppearance,
            hostileReader,
            appearances,
            readers
        ) { lookFields, readFields, oldLook, oldRead ->
            val got = opted(
                file(
                    """"appearance":${json(lookFields)},""" +
                        """"reader":${json(readFields)}"""
                )
            )
            assertEquals(
                lookFields.fold(oldLook) { was, field ->
                    field.apply(was)
                },
                got.mergeAppearance(oldLook)
            )
            assertEquals(
                readFields.fold(oldRead) { was, field ->
                    field.apply(was)
                },
                got.mergeReader(oldRead)
            )
        }
    }

    @Test
    fun import_readsOnlyKnownCheckRatesAndIcons(): Unit = runBlocking {
        val _ = checkAll(seeded, rateTexts, iconTexts) { rate, icon ->
            val got = opted(
                file(
                    """"checks":${rate.first},""" +
                        """"launcherIcon":${icon.first}"""
                )
            )
            assertEquals(rate.second, got.checks)
            assertEquals(icon.second, got.icon)
        }
    }

    private fun file(settings: String) =
        """{"format":"momiji-library","version":3,"novels":[],""" +
            """"settings":{$settings}}"""

    private fun opted(text: String): BackupPreferences {
        val doc = readLibraryBackup(text.byteInputStream())
        return checkNotNull(
            BackupPreferences.fromImport(doc.settings, true)
        )
    }
}
