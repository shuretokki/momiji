package io.github.shuretokki.sonnet.library

import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.News
import io.github.shuretokki.sonnet.design.Notice
import io.github.shuretokki.sonnet.design.NoticeAction
import io.github.shuretokki.sonnet.design.Notices
import io.github.shuretokki.sonnet.design.undo
import java.io.IOException
import kotlinx.coroutines.flow.first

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
        val old = shelf.first().find(seed.key)
        edit(seed, change)
        val new = shelf.first().find(seed.key)
        val news = newsBetween(old, new) {
            if (old != null) edit(old) { old }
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
        val old = shelf.first().novels
        clearHistory()
        notices.show(
            Notice(
                R.string.history_cleared,
                R.drawable.ph_clock_counter_clockwise,
                News.Removed,
                action = undo {
                    for (novel in old) edit(novel) { novel }
                }
            )
        )
    } catch (_: IOException) {
        notices.show(saveFailed { clearHistoryAloud(notices) })
    }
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
    new: NovelRecord?,
    back: suspend () -> Unit
): Notice? {
    val was = old?.saved == true
    val now = new?.saved == true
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

        old?.place != null && new?.place == null -> Notice(
            R.string.removed_history,
            R.drawable.ph_clock_counter_clockwise,
            News.Removed,
            action = undo(back)
        )

        else -> null
    }
}
