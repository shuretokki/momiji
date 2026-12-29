package io.github.shuretokki.momiji.library

import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.News
import io.github.shuretokki.momiji.design.Notice
import io.github.shuretokki.momiji.design.NoticeAction
import io.github.shuretokki.momiji.design.Notices
import io.github.shuretokki.momiji.design.undo
import java.io.IOException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Change one novel, and say what happened.
 *
 * A removal offers undo. If a write fails, keep this record as before
 * and offer a retry in a failure notice.
 *
 * Only bookmark changes and removal of reading history get a notice.
 *
 * @param seed Display data and bookmark for an unknown novel.
 * @param notices Where a message goes.
 * @param change New record from an old one.
 */
internal suspend fun NovelLibrary.editAloud(
    seed: NovelRecord,
    notices: Notices,
    change: (NovelRecord) -> NovelRecord
) {
    try {
        var old: NovelRecord? = null
        lateinit var new: NovelRecord
        editHistory(seed.key) { shelf ->
            old = shelf.find(seed.key)
            val base = seed.forgotten().copy(
                tracksFinished = seed.tracksFinished
            )
            shelf.edit(base) { change(it).also { next -> new = next } }
        }
        val back = old?.let { ShelfUndo(listOf(RecordUndo(it, new))) }
        newsBetween(old, new) { back?.apply(this, notices) }
            ?.let(notices::show)
    } catch (_: IOException) {
        notices.show(
            saveFailed { editAloud(seed, notices, change) }
        )
    }
}

/**
 * Forget reading places and elapsed time, and offer to restore history.
 *
 * If saving fails, show a notice with a retry action.
 *
 * @param notices Where to offer undo or report a save failure.
 */
internal suspend fun NovelLibrary.clearHistoryAloud(notices: Notices) {
    try {
        var edits = emptyList<RecordUndo>()
        editHistory { shelf ->
            edits = shelf.novels.map { RecordUndo(it, it.forgotten()) }
            shelf.withoutHistory()
        }
        val back = ShelfUndo(edits)
        notices.show(
            Notice(
                R.string.history_cleared,
                R.drawable.solar_history,
                News.Removed,
                action = undo { back.apply(this, notices) }
            )
        )
    } catch (_: IOException) {
        notices.show(saveFailed { clearHistoryAloud(notices) })
    }
}

/**
 * Choose a notice for a bookmark change or removal of reading history.
 *
 * @param old Record before editing, or null if previously unknown.
 * @param new Record after editing, even if removed from a shelf.
 * @param back Action to undo a removal.
 * @return Notice for this change, or null for other edits.
 */
private fun newsBetween(
    old: NovelRecord?,
    new: NovelRecord,
    back: suspend () -> Unit
): Notice? {
    val was = old?.saved == true
    val now = new.saved
    return when {
        now && !was -> Notice(
            R.string.added_saved,
            R.drawable.solar_bookmark_fill
        )

        was && !now -> Notice(
            R.string.removed_saved,
            R.drawable.solar_bookmark,
            News.Removed,
            action = undo(back)
        )

        old?.hasHistory == true && !new.hasHistory -> Notice(
            R.string.removed_history,
            R.drawable.solar_history,
            News.Removed,
            action = undo(back)
        )

        else -> null
    }
}

private class ShelfUndo(private val edits: List<RecordUndo>) {
    private val lock = Mutex()
    private var applied = false

    suspend fun apply(library: NovelLibrary, notices: Notices) {
        try {
            lock.withLock {
                if (applied) return
                withContext(NonCancellable) {
                    library.updateShelf(::restore)
                    applied = true
                }
            }
        } catch (_: IOException) {
            notices.show(saveFailed { apply(library, notices) })
        }
    }

    private fun restore(shelf: NovelShelf): NovelShelf {
        val byKey = shelf.novels.associateByTo(linkedMapOf()) { it.key }
        for (edit in edits) {
            val key = edit.old.key
            val now = byKey[key] ?: edit.new.takeUnless { it.kept }
            if (now != null) byKey[key] = edit.restore(now)
        }
        return shelf.copy(novels = byKey.values.filter { it.kept })
    }
}

private class RecordUndo(val old: NovelRecord, val new: NovelRecord) {
    fun restore(now: NovelRecord) = now.copy(
        name = prior(now.name, new.name, old.name),
        sourceName = prior(
            now.sourceName,
            new.sourceName,
            old.sourceName
        ),
        cover = prior(now.cover, new.cover, old.cover),
        saved = prior(now.saved, new.saved, old.saved),
        pinned = prior(now.pinned, new.pinned, old.pinned),
        place = prior(now.place, new.place, old.place),
        readAtMs = prior(now.readAtMs, new.readAtMs, old.readAtMs),
        readDays = (old.readDays - new.readDays.toSet())
            .plus(now.readDays).distinct().sorted(),
        readingDurationMs = now.readingDurationMs +
            (old.readingDurationMs - new.readingDurationMs),
        seenCount = prior(now.seenCount, new.seenCount, old.seenCount),
        newCount = prior(now.newCount, new.newCount, old.newCount),
        finished = now.finished + (old.finished - new.finished) -
            (new.finished - old.finished),
        // an older place still needs its one-time list of read chapters.
        tracksFinished = if (now.place == new.place) {
            old.tracksFinished
        } else {
            now.tracksFinished
        }
    )

    private fun <T> prior(now: T, after: T, before: T): T =
        if (now == after) before else now
}

private fun saveFailed(again: suspend () -> Unit) = Notice(
    R.string.save_failed,
    R.drawable.solar_danger_circle,
    News.Failed,
    action = NoticeAction(R.string.retry, run = again)
)
