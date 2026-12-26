package io.github.shuretokki.sonnet.novel

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.TextBone
import io.github.shuretokki.sonnet.design.pulse
import io.github.shuretokki.sonnet.shared.Dimens

private const val SOFT_ALPHA = 0.8f
private const val ARROW_FILL_ALPHA = 0.14f

/**
 * Show what a person can do with a novel.
 *
 * @param size Large also names which chapter opens.
 */
@Composable
internal fun BannerButtons(
    state: NovelState,
    callbacks: NovelCallbacks,
    modifier: Modifier = Modifier,
    size: ButtonSize = ButtonSize.Regular
) = Row(
    modifier.padding(vertical = Dimens.spaceXs),
    Arrangement.spacedBy(Dimens.spaceSm)
) {
    ReadButton(state, callbacks, size)
    SaveButton(state, size, callbacks.onSave)
    state.website?.let { website ->
        val browser = LocalUriHandler.current
        IconCapsule(
            R.drawable.ph_globe,
            stringResource(R.string.website),
            size
        ) { browser.openUri(website) }
    }
}

@Composable
private fun SaveButton(
    state: NovelState,
    size: ButtonSize,
    onSave: () -> Unit
) {
    val known = state.novel != null || state.record != null
    if (!known && !state.waiting) return
    val saved = state.record?.saved == true
    val icon = if (saved) {
        R.drawable.ph_bookmark_simple_fill
    } else {
        R.drawable.ph_bookmark_simple
    }
    val label = if (saved) R.string.unsave else R.string.save
    IconCapsule(
        icon,
        stringResource(label),
        size,
        onSave.takeIf { known }
    )
}

@Composable
private fun RowScope.ReadButton(
    state: NovelState,
    callbacks: NovelCallbacks,
    size: ButtonSize
) {
    val place = state.record?.place
    val first = state.firstChapter
    val read: (() -> Unit)? = when {
        place != null -> ({ callbacks.onContinue(place) })
        first != null -> ({ callbacks.onRead(first) })
        state.waiting -> null
        else -> return
    }
    val label = stringResource(
        if (place == null) R.string.read else R.string.resume
    )
    if (size == ButtonSize.Large) {
        SonnetButton(read, Modifier.weight(1f), size = size) {
            PlayIcon(20.dp)
            WhereTo(label, place?.name ?: first?.name)
        }
    } else {
        SonnetButton(read, size = size) {
            PlayIcon(16.dp)
            Text(label, Modifier.padding(start = Dimens.spaceSm))
        }
    }
}

@Composable
private fun PlayIcon(size: Dp) = Icon(
    painterResource(R.drawable.ph_play_fill),
    null,
    Modifier.size(size)
)

/** Name an action, with its chapter below and an arrow after it. */
@Composable
private fun RowScope.WhereTo(label: String, chapter: String?) {
    val c = SonnetTheme.colors
    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
        Text(label, maxLines = 1)
        if (chapter == null) {
            TextBone(
                SonnetTheme.text.label,
                Modifier.width(96.dp).pulse()
            )
        } else {
            Text(
                chapter,
                color = c.onHero.copy(alpha = SOFT_ALPHA),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = SonnetTheme.text.label
            )
        }
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        Modifier.size(36.dp).background(
            c.onHero.copy(alpha = ARROW_FILL_ALPHA),
            SonnetTheme.shapes.medium
        ),
        Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.ph_arrow_left),
            null,
            Modifier.size(18.dp).scale(if (rtl) 1f else -1f, 1f)
        )
    }
}

@Composable
private fun IconCapsule(
    @DrawableRes icon: Int,
    label: String,
    size: ButtonSize,
    onClick: (() -> Unit)?
) = SonnetButton(
    onClick,
    Modifier.widthIn(
        min = if (size == ButtonSize.Large) 52.dp else 56.dp
    ),
    ButtonLook.Quiet,
    size
) { Icon(painterResource(icon), label, Modifier.size(20.dp)) }
