package io.github.shuretokki.sonnet.design

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.shared.Dimens
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

private const val TINT_ALPHA = 0.16f
private const val PLAIN_ALPHA = 0.08f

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

/** Messages from any page. A new one replaces an older one. */
internal class Notices {
    private val queue = Channel<Notice>(Channel.CONFLATED)
    val all = queue.receiveAsFlow()

    fun show(notice: Notice) {
        val _ = queue.trySend(notice)
    }
}

private class NoticeVisuals(
    val notice: Notice,
    override val message: String,
    override val actionLabel: String?
) : SnackbarVisuals {
    override val withDismissAction = false
    override val duration = if (actionLabel == null) {
        SnackbarDuration.Short
    } else {
        SnackbarDuration.Long
    }
}

/**
 * Show messages one at a time.
 *
 * @param notices Messages to show.
 * @param onOpen Action that opens a page from a message.
 */
@Composable
internal fun NoticeHost(notices: Notices, onOpen: (NavKey) -> Unit) {
    val bar = remember { SnackbarHostState() }
    val texts = LocalResources.current
    val open by rememberUpdatedState(onOpen)
    // a page change must not stop an undo that already began.
    val scope = rememberCoroutineScope()
    LaunchedEffect(notices, texts) {
        notices.all.collectLatest { notice ->
            val action = notice.action
            val res = bar.showSnackbar(
                NoticeVisuals(
                    notice,
                    texts.getString(notice.text, notice.name),
                    action?.let { texts.getString(it.label) }
                )
            )
            if (res == SnackbarResult.ActionPerformed) {
                action?.page?.let(open)
                val _ = scope.launch { action?.run() }
            }
        }
    }
    SnackbarHost(bar) { data ->
        (data.visuals as? NoticeVisuals)?.let { Capsule(data, it) }
    }
}

@Composable
private fun Capsule(data: SnackbarData, visuals: NoticeVisuals) {
    val c = SonnetTheme.colors
    val shape = SonnetTheme.shapes.small
    Row(
        Modifier.padding(Dimens.spaceMd, Dimens.spaceSm)
            .shadow(12.dp, shape).background(c.page, shape)
            .background(c.raised, shape).outlined(shape)
            .heightIn(min = 48.dp).height(IntrinsicSize.Min)
            .padding(start = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Bubble(visuals.notice)
        Text(
            visuals.message,
            Modifier.weight(1f, fill = false)
                .padding(10.dp, Dimens.spaceXs)
                .padding(end = Dimens.spaceXs),
            color = c.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.setting
        )
        visuals.actionLabel?.let { Action(it, data::performAction) }
    }
}

@Composable
private fun RowScope.Action(label: String, onClick: () -> Unit) {
    val c = SonnetTheme.colors
    Box(
        Modifier.width(1.dp).shapeHeight(20.dp)
            .background(c.text.copy(alpha = TINT_ALPHA))
    )
    Box(
        Modifier.align(Alignment.CenterVertically).fillMaxHeight()
            .pressRow(onClick = onClick)
            .padding(start = 14.dp, end = 20.dp),
        Alignment.Center
    ) {
        Text(
            label,
            color = c.action,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            style = SonnetTheme.text.note
        )
    }
}

@Composable
private fun Bubble(notice: Notice) {
    val c = SonnetTheme.colors
    val bad = MaterialTheme.colorScheme.error
    val (tint, fill) = when (notice.tone) {
        News.Done -> c.action to c.action.copy(alpha = TINT_ALPHA)
        News.Removed -> c.text to c.text.copy(alpha = PLAIN_ALPHA)
        News.Failed -> bad to bad.copy(alpha = TINT_ALPHA)
    }
    Box(
        Modifier.size(34.dp)
            .background(fill, SonnetTheme.shapes.small),
        Alignment.Center
    ) {
        Icon(
            painterResource(notice.icon),
            null,
            Modifier.size(18.dp),
            tint
        )
    }
}
