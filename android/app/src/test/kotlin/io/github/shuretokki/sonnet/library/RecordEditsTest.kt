package io.github.shuretokki.sonnet.library

import androidx.datastore.core.DataStore
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.Notices
import io.github.shuretokki.sonnet.plugin.SourceKey
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecordEditsTest {
    private val novel = NovelRecord(
        NovelKey(SourceKey("https://example.test", "a"), "/n"),
        "Novel",
        "Source",
        saved = true
    )

    private class Memory(
        first: NovelShelf,
        private val broken: Boolean = false
    ) : DataStore<NovelShelf> {
        private val held = MutableStateFlow(first)
        override val data: Flow<NovelShelf> = held

        override suspend fun updateData(
            transform: suspend (NovelShelf) -> NovelShelf
        ): NovelShelf {
            if (broken) throw IOException("Disk is full")
            held.value = transform(held.value)
            return held.value
        }
    }

    @Test(timeout = 5000)
    fun editAloud_undoesRemoval() = runBlocking {
        val library = NovelLibrary(Memory(NovelShelf(listOf(novel))))
        val notices = Notices()
        library.editAloud(novel, notices) { it.copy(saved = false) }
        assertNull(library.shelf.first().find(novel.key))
        val notice = notices.all.first()
        assertEquals(R.string.removed_saved, notice.text)
        notice.action?.run()
        assertEquals(novel, library.shelf.first().find(novel.key))
    }

    @Test(timeout = 5000)
    fun editAloud_saysSaved() = runBlocking {
        val library = NovelLibrary(Memory(NovelShelf()))
        val notices = Notices()
        library.editAloud(novel, notices) { it.copy(saved = true) }
        val notice = notices.all.first()
        assertEquals(R.string.added_saved, notice.text)
        assertNull(notice.action)
    }

    @Test(timeout = 5000)
    fun clearHistoryAloud_undoesClearing() = runBlocking {
        val read = novel.copy(
            saved = false,
            place = ReadingPlace("/1", "Chapter 1", listPage = 1)
        )
        val library = NovelLibrary(Memory(NovelShelf(listOf(read))))
        val notices = Notices()
        library.clearHistoryAloud(notices)
        assertNull(library.shelf.first().find(read.key))
        notices.all.first().action?.run()
        assertEquals(read, library.shelf.first().find(read.key))
    }

    @Test(timeout = 5000)
    fun editAloud_reportsFailedWrite() = runBlocking {
        val store = Memory(NovelShelf(listOf(novel)), broken = true)
        val library = NovelLibrary(store)
        val notices = Notices()
        library.editAloud(novel, notices) { it.copy(saved = false) }
        assertEquals(R.string.save_failed, notices.all.first().text)
        assertEquals(novel, library.shelf.first().find(novel.key))
    }
}
