package io.github.shuretokki.sonnet.design

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.R
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

/** Messages from any page. A new one replaces an older one. */
internal class Notices {
    private val queue = Channel<Notice>(Channel.CONFLATED)
    val all = queue.receiveAsFlow()

    fun show(notice: Notice) {
        val _ = queue.trySend(notice)
    }
}

/** Kind of news, which picks a color. */
internal enum class News { Done, Removed, Failed }

/**
 * What a person can do about a message.
 *
 * @property page Page to open, or null.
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
 * @property name Text for a placeholder in [text], or null.
 */
internal class Notice(
    @StringRes val text: Int,
    @DrawableRes val icon: Int,
    val tone: News = News.Done,
    val name: String? = null,
    val action: NoticeAction? = null
)

/** Offer to take a change back. */
internal fun undo(run: suspend () -> Unit) =
    NoticeAction(R.string.undo, run = run)
