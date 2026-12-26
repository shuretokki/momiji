package io.github.shuretokki.sonnet.library

import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.Notice
import io.github.shuretokki.sonnet.design.Notices
import java.io.IOException
import kotlinx.coroutines.flow.first

/**
 * Change one novel, and tell a person when something is lost.
 *
 * A removal offers to undo itself. A failed write leaves this novel as
 * it was and says so.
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
        val text = old?.lossIn(new) ?: return
        notices.show(Notice(text) { edit(old) { old } })
    } catch (_: IOException) {
        notices.show(Notice(R.string.save_failed))
    }
}

/** Name what a person lost between two records, or null. */
internal fun NovelRecord.lossIn(new: NovelRecord?) = when {
    saved && new?.saved != true -> R.string.removed_saved
    place != null && new?.place == null -> R.string.removed_history
    else -> null
}
