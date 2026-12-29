package io.github.shuretokki.momiji.home

import androidx.datastore.core.DataStore
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.News
import io.github.shuretokki.momiji.design.Notice
import io.github.shuretokki.momiji.design.NoticeAction
import io.github.shuretokki.momiji.design.Notices
import io.github.shuretokki.momiji.design.undo
import java.io.IOException

/**
 * Save a novel's visibility on Home and offer undo after a change.
 *
 * If saving fails, show a notice with a retry action.
 *
 * @param novel Hidden entry to add or remove.
 * @param notices Where to show undo and retry actions.
 * @param hide True to hide this novel, false to restore visibility.
 * @param offerUndo Whether to show undo after a saved change.
 */
internal suspend fun DataStore<HomeCache>.setHiddenAloud(
    novel: HiddenNovel,
    notices: Notices,
    hide: Boolean = true,
    offerUndo: Boolean = true
) {
    try {
        var changed = false
        val _ = updateData { old ->
            val next = if (hide) old.hide(novel) else old.restore(novel)
            changed = next != old
            next
        }
        if (changed && offerUndo) {
            val back = undo {
                setHiddenAloud(novel, notices, !hide, offerUndo = false)
            }
            notices.show(visibilityNotice(hide, back))
        }
    } catch (_: IOException) {
        notices.show(
            Notice(
                R.string.save_failed,
                R.drawable.solar_danger_circle,
                News.Failed,
                action = NoticeAction(R.string.retry) {
                    setHiddenAloud(novel, notices, hide, offerUndo)
                }
            )
        )
    }
}

private fun visibilityNotice(hide: Boolean, action: NoticeAction) =
    if (hide) {
        Notice(
            R.string.hidden_from_home,
            R.drawable.solar_minus,
            News.Removed,
            action = action
        )
    } else {
        Notice(
            R.string.shown_on_home,
            R.drawable.solar_check,
            action = action
        )
    }
