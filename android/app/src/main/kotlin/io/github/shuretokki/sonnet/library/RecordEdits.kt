package io.github.shuretokki.sonnet.library

import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.News
import io.github.shuretokki.sonnet.design.Notice
import io.github.shuretokki.sonnet.design.NoticeAction
import io.github.shuretokki.sonnet.design.Notices
import io.github.shuretokki.sonnet.design.undo
import java.io.IOException

/**
 * Change one novel, and say what happened.
 *
 * A removal offers to undo itself. A failed write leaves this novel as
 * it was, says so and offers to try again.
 *
 * @param seed Record to start from when this novel is unknown.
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
        updateShelf { shelf ->
            old = shelf.find(seed.key)
            shelf.edit(seed) { change(it).also { next -> new = next } }
        }
        val news = newsBetween(old, new) {
            old?.let {
                restoreAloud(notices, listOf(RecordUndo(it, new)))
            }
        }
        if (news != null) notices.show(news)
    } catch (_: IOException) {
        notices.show(
            saveFailed { editAloud(seed, notices, change) }
        )
    }
}

/** Forget every reading place, and offer to bring them back. */
internal suspend fun NovelLibrary.clearHistoryAloud(notices: Notices) {
    try {
        var edits = emptyList<RecordUndo>()
        updateShelf { shelf ->
            edits = shelf.novels.map { RecordUndo(it, it.forgotten()) }
            shelf.withoutHistory()
        }
        notices.show(
            Notice(
                R.string.history_cleared,
                R.drawable.ph_clock_counter_clockwise,
                News.Removed,
                action = undo { restoreAloud(notices, edits) }
            )
        )
    } catch (_: IOException) {
        notices.show(saveFailed { clearHistoryAloud(notices) })
    }
}

private suspend fun NovelLibrary.restoreAloud(
    notices: Notices,
    edits: List<RecordUndo>
) {
    try {
        updateShelf { shelf ->
            val byKey =
                shelf.novels.associateByTo(linkedMapOf()) { it.key }
            for (edit in edits) {
                val key = edit.old.key
                val now = byKey[key] ?: edit.new.takeUnless { it.kept }
                if (now != null) byKey[key] = edit.restore(now)
            }
            shelf.copy(novels = byKey.values.filter { it.kept })
        }
    } catch (_: IOException) {
        notices.show(saveFailed { restoreAloud(notices, edits) })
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
    R.drawable.ph_warning_circle,
    News.Failed,
    action = NoticeAction(R.string.retry, run = again)
)

/** Say what changed between two records, or return null. */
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
            R.drawable.ph_bookmark_simple_fill
        )

        was && !now -> Notice(
            R.string.removed_saved,
            R.drawable.ph_bookmark_simple,
            News.Removed,
            action = undo(back)
        )

        old?.place != null && new.place == null -> Notice(
            R.string.removed_history,
            R.drawable.ph_clock_counter_clockwise,
            News.Removed,
            action = undo(back)
        )

        else -> null
    }
}
