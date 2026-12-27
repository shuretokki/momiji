package io.github.shuretokki.sonnet.design

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.R
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

/** Keep only one pending message across all pages. */
internal class Notices {
    private val queue = Channel<Notice>(Channel.CONFLATED)
    val all = queue.receiveAsFlow()

    /**
     * Queue a message and replace any message still waiting to be read.
     *
     * @param notice Message for a notice host to display.
     */
    fun show(notice: Notice) {
        val _ = queue.trySend(notice)
    }
}

/** Kind of news, which picks a color. */
internal enum class News { Done, Removed, Failed }

/**
 * What a person can do about a message.
 *
 * @property label String resource for this action's button.
 * @property page Destination to open, or null to skip navigation.
 * @property run Work to do, such as taking a change back.
 */
internal class NoticeAction(
    @StringRes val label: Int,
    val page: NavKey? = null,
    val run: suspend () -> Unit = {}
)

/**
 * Short message above a navigation bar.
 *
 * @property text String resource for this message.
 * @property icon Decorative drawable resource.
 * @property tone Kind of message, which sets its icon colors.
 * @property name Placeholder text for [text], or null for empty text.
 * @property action Button for this message, or null for no action.
 */
internal class Notice(
    @StringRes val text: Int,
    @DrawableRes val icon: Int,
    val tone: News = News.Done,
    val name: String? = null,
    val action: NoticeAction? = null
)

/**
 * Offer to take a change back.
 *
 * @param run Work that reverses a change.
 * @return Notice action with a localized undo label and no navigation.
 */
internal fun undo(run: suspend () -> Unit) =
    NoticeAction(R.string.undo, run = run)
