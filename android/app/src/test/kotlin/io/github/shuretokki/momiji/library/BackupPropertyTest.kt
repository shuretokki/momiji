package io.github.shuretokki.momiji.library

import io.github.shuretokki.momiji.plugin.OWN_FILES
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.seeded
import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.list
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

private val lists = listOf(
    "https://list.example/a.json",
    "https://list.example/b.json"
)

private val pluginSets = arbitrary {
    val ids = listOf(
        SourceKey(lists[0], "one"),
        SourceKey(lists[1], "二"),
        SourceKey(OWN_FILES, "mine")
    )
    BackupPlugins(
        Arb.list(Arb.element(lists), 0..2).bind(),
        Arb.list(Arb.element(ids), 0..3).bind()
    )
}

class BackupPropertyTest {
    @Test
    fun exportThenImport_keepsEveryPortableField(): Unit = runBlocking {
        val _ = checkAll(seeded, rows, pluginSets) { list, plugins ->
            val shelf = NovelShelf(list.distinctBy { it.key })
            val doc = transfer(shelf, plugins)
            val kept = shelf.novels.filter { it.holdsSomething() }
            assertEquals(
                kept.map { it.portable() },
                NovelShelf().mergeBackup(doc).novels
            )
            assertEquals(plugins, doc.plugins)
        }
    }

    @Test
    fun importingTwice_equalsImportingOnce(): Unit = runBlocking {
        val _ = checkAll(seeded, shelves, rows) { local, incoming ->
            // a backup file may list one title more than once.
            val doc = transfer(NovelShelf(incoming))
            val once = local.mergeBackup(doc)
            assertEquals(once, once.mergeBackup(doc))
        }
    }

    @Test
    fun import_keepsWhatEitherSideKnew(): Unit = runBlocking {
        val rates = Arb.enum<CheckRate>()
        val _ =
            checkAll(seeded, shelves, shelves, rates) { a, peer, rate ->
                val local = a.copy(checks = rate)
                val doc = transfer(peer)
                val merged = local.mergeBackup(doc)
                val incoming = NovelShelf().mergeBackup(doc).novels
                val sides = (local.novels + incoming).groupBy { it.key }
                assertEquals(
                    sides.keys.toList(),
                    merged.novels.map { it.key }
                )
                assertEquals(local.checks, merged.checks)
                for (row in merged.novels) {
                    assertKeeps(sides.getValue(row.key), row)
                }
            }
    }

    @Test
    fun mergedShelf_canBeExportedAgain(): Unit = runBlocking {
        val _ = checkAll(seeded, shelves, shelves) { local, peer ->
            val merged = local.mergeBackup(transfer(peer))
            val again = NovelShelf().mergeBackup(transfer(merged))
            assertEquals(
                merged.novels.map { it.portable() },
                again.novels
            )
        }
    }

    private fun transfer(
        shelf: NovelShelf,
        plugins: BackupPlugins = BackupPlugins()
    ): LibraryBackup = readLibraryBackup(
        shelf.encodeBackup(plugins).inputStream()
    )
}

// a backup leaves out covers, chapter checks, genres and status.
private fun NovelRecord.portable() = NovelRecord(
    key = key,
    name = name,
    sourceName = sourceName,
    saved = saved,
    pinned = pinned,
    place = place,
    readAtMs = readAtMs,
    readDays = readDays,
    finished = finished,
    tracksFinished = tracksFinished,
    learnedKind = saidKind ?: learnedKind,
    readingDurationMs = readingDurationMs
)

private fun assertKeeps(sides: List<NovelRecord>, row: NovelRecord) {
    assertEquals(sides.any { it.saved }, row.saved)
    assertEquals(sides.any { it.pinned }, row.pinned)
    assertEquals(sides.flatMap { it.finished }.toSet(), row.finished)
    // one reading must never count twice.
    assertEquals(
        sides.maxOf { it.readingDurationMs },
        row.readingDurationMs
    )
    assertEquals(
        sides.flatMap { it.readDays }.toSortedSet().toList()
            .takeLast(MAX_READ_DAYS),
        row.readDays
    )
    val placed = sides.filter { it.place != null }
    val latest = placed.maxOfOrNull { it.readAtMs }
    if (latest == null) {
        assertEquals(null, row.place)
    } else {
        // on a tie, a title on this device keeps its own place.
        val winner = placed.first { it.readAtMs == latest }
        assertEquals(winner.place, row.place)
        assertEquals(latest, row.readAtMs)
    }
}
