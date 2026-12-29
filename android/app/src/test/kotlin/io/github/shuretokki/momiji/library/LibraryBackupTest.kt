package io.github.shuretokki.momiji.library

import androidx.datastore.core.DataStore
import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.OWN_FILES
import io.github.shuretokki.momiji.plugin.SourceKey
import java.nio.charset.CharacterCodingException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class LibraryBackupTest {
    private val key = NovelKey(
        SourceKey("https://list.example", "a"),
        NovelPath("/n")
    )
    private val novel =
        NovelRecord(key, "Novel", "Source", saved = true)
    private val one = ChapterPath("/1")
    private val two = ChapterPath("/2")
    private val oldPlace = ReadingPlace(one, "One", 1, item = 2)
    private val newPlace = ReadingPlace(two, "Two", 2, offsetPx = 40)

    @Test
    fun mergeBackup_preservesAndCombinesRecordsOnRetry() {
        val local = novel.copy(
            place = oldPlace,
            readAtMs = 10,
            readDays = listOf(3),
            finished = setOf(one),
            readingDurationMs = 300,
            cover = "https://covers.example/n",
            newCount = 4
        )
        val peer = novel.copy(
            key = key.copy(path = NovelPath("/m"))
        )
        val incoming = novel.copy(
            saved = false,
            pinned = true,
            place = newPlace,
            readAtMs = 20,
            readDays = listOf(3, 4),
            finished = setOf(two),
            readingDurationMs = 100,
            tracksFinished = true
        )
        val durationOnly = incoming.copy(
            key = key.copy(source = SourceKey(OWN_FILES, "a")),
            place = null,
            readingDurationMs = 500
        )
        val backup = transfer(incoming, local, durationOnly)
        val shelf = NovelShelf(
            listOf(local, peer),
            CheckRate.Daily
        )
        val merged = shelf.mergeBackup(backup)
        val want = local.copy(
            pinned = true,
            place = newPlace,
            readAtMs = 20,
            readDays = listOf(3, 4),
            finished = setOf(one, two),
            tracksFinished = true
        )
        assertEquals(
            listOf(want, peer, durationOnly),
            merged.novels
        )
        assertEquals(CheckRate.Daily, merged.checks)
        assertEquals(merged, merged.mergeBackup(backup))
    }

    @Test
    fun encodeBackup_omitsDeviceAndFetchedFields() {
        val local = novel.copy(
            cover = "https://covers.example/n",
            checkedAtMs = 10,
            seenCount = 10,
            genres = listOf("Genre"),
            completed = true
        )
        val drop = local.copy(saved = false)
        val bytes = NovelShelf(
            listOf(local, drop),
            CheckRate.Daily
        ).encodeBackup()
        val doc = readLibraryBackup(bytes.inputStream())
        val shelf = NovelShelf().mergeBackup(doc)
        assertEquals(NovelShelf(listOf(novel)), shelf)
    }

    @Test
    fun mergeBackup_keepsBackfillForLegacyReadingPlace() = runBlocking {
        val json = """
            {"novels":[{
                "key":{
                    "source":{
                        "listUrl":"https://list.example","id":"a"
                    },
                    "path":"/n"
                },
                "name":"Novel","sourceName":"Source",
                "place":{"path":"/2","name":"Two","listPage":2},
                "readAtMs":20
            }]}
        """.trimIndent()
        val old = NovelShelfSerializer.readFrom(
            json.byteInputStream()
        )
        val local = novel.copy(
            place = oldPlace,
            readAtMs = 10,
            tracksFinished = true
        )
        val doc = readLibraryBackup(
            old.encodeBackup().inputStream()
        )
        val row = NovelShelf(listOf(local)).mergeBackup(doc)
            .novels.single()
        assertEquals(two, row.place?.path)
        assertEquals(0L, row.readingDurationMs)
        assertFalse(row.tracksFinished)
        val links = listOf(
            ChapterLink("One", one),
            ChapterLink("Two", two)
        )
        assertEquals(
            setOf(one),
            row.withLegacyFinished(links).finished
        )
    }

    @Test
    fun readLibraryBackup_rejectsInvalidFiles() {
        val entry = novel.copy(
            place = oldPlace,
            readingDurationMs = 300
        )
        val json = NovelShelf(listOf(entry)).encodeBackup()
            .decodeToString()
        val cases = listOf(
            "{",
            "{}",
            json.replace("/n", ""),
            json.replace("\"item\":2", "\"item\":-2"),
            json.replace(
                "\"readingDurationMs\":300",
                "\"readingDurationMs\":-1"
            )
        )
        for (bad in cases) {
            val _ = assertThrows(IllegalArgumentException::class.java) {
                val _ = readLibraryBackup(bad.byteInputStream())
            }
        }
        val _ = assertThrows(CharacterCodingException::class.java) {
            val _ = readLibraryBackup(byteArrayOf(-1).inputStream())
        }
    }

    @Test
    fun readLibraryBackup_rejectsUnsupportedAndOversizedFiles() {
        val json = """
            {"format":"momiji-library","version":4,"novels":[]}
        """.trimIndent()
        val _ = assertThrows(UnsupportedBackup::class.java) {
            val _ = readLibraryBackup(json.byteInputStream())
        }
        val _ = assertThrows(BackupTooLarge::class.java) {
            val src = ByteArray(MAX_BACKUP_BYTES + 1).inputStream()
            val _ = readLibraryBackup(src)
        }
    }

    @Test
    fun importBackup_mergesLatestShelfInOneUpdate() = runBlocking {
        val store = ShelfStore()
        val lib = NovelLibrary(store)
        val src = novel.copy(readingDurationMs = 300)
        val doc = transfer(src)
        store.data.value = NovelShelf(listOf(novel.copy(pinned = true)))

        lib.importBackup(doc)

        assertEquals(1, store.writes)
        val saved = src.copy(pinned = true)
        assertEquals(saved, store.data.value.novels.single())
        lib.importBackup(doc)
        assertEquals(saved, store.data.value.novels.single())
    }

    @Test
    fun importBackup_appliesConfirmedChecksWithLibrary() = runBlocking {
        val db = ShelfStore()
        val lib = NovelLibrary(db)
        val doc = transfer(novel)
        db.data.value = NovelShelf(checks = CheckRate.Daily)

        lib.importBackup(doc)
        assertEquals(CheckRate.Daily, db.data.value.checks)
        assertEquals(listOf(novel), db.data.value.novels)

        lib.importBackup(doc, CheckRate.Off)
        assertEquals(CheckRate.Off, db.data.value.checks)
        assertEquals(listOf(novel), db.data.value.novels)
        assertEquals(2, db.writes)
    }

    private fun transfer(vararg rows: NovelRecord): LibraryBackup =
        readLibraryBackup(
            NovelShelf(rows.toList()).encodeBackup().inputStream()
        )

    private class ShelfStore : DataStore<NovelShelf> {
        override val data = MutableStateFlow(NovelShelf())
        var writes = 0

        override suspend fun updateData(
            transform: suspend (NovelShelf) -> NovelShelf
        ): NovelShelf {
            data.value = transform(data.value)
            writes++
            return data.value
        }
    }
}
