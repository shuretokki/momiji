package io.github.shuretokki.momiji.novel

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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.Fade
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.TextBone
import io.github.shuretokki.momiji.design.pulse
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Offer reading, saving, and website actions for a novel.
 *
 * If there is a saved place, offer Resume. Otherwise offer Read
 * when a first chapter is available. Hide Website without a link.
 *
 * @param state Reading place, available chapters, and website.
 * @param callbacks Actions for reading and saving this novel.
 * @param modifier Layout for all buttons in this row.
 * @param size Button size. Large also names which chapter opens.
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
            R.drawable.solar_global,
            stringResource(R.string.website),
            size
        ) { browser.openUri(website) }
    }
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
        MomijiButton(read, Modifier.weight(1f), size = size) {
            PlayIcon(IconSize.medium)
            WhereTo(label, place?.name ?: first?.name)
        }
    } else {
        MomijiButton(read, size = size) {
            PlayIcon(IconSize.small)
            Text(label, Modifier.padding(start = Dimens.spaceSm))
        }
    }
}

@Composable
private fun PlayIcon(size: Dp) = Icon(
    painterResource(R.drawable.solar_play_fill),
    null,
    Modifier.size(size)
)

private val ICON_BUTTON_WIDTH = 56.dp
private val CHAPTER_BONE = 96.dp

/**
 * Label a reading action and show a placeholder until a chapter loads.
 *
 * @param label Action name, such as Read or Resume.
 * @param chapter Chapter title, or null to show a placeholder.
 */
@Composable
private fun RowScope.WhereTo(label: String, chapter: String?) {
    val c = MomijiTheme.colors
    Column(Modifier.weight(1f).padding(horizontal = Dimens.spaceTile)) {
        Text(label, maxLines = 1)
        if (chapter == null) {
            TextBone(
                MomijiTheme.text.label,
                Modifier.width(CHAPTER_BONE).pulse()
            )
        } else {
            Text(
                chapter,
                color = c.onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MomijiTheme.text.label
            )
        }
    }
    Box(
        Modifier.size(RowSize.chip).background(
            c.onHero.copy(alpha = Fade.TINT),
            MomijiTheme.shapes.medium
        ),
        Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.solar_arrow_left),
            null,
            Modifier.size(IconSize.medium).scale(-1f, 1f)
        )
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
        R.drawable.solar_bookmark_fill
    } else {
        R.drawable.solar_bookmark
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
private fun IconCapsule(
    @DrawableRes icon: Int,
    label: String,
    size: ButtonSize,
    onClick: (() -> Unit)?
) = MomijiButton(
    onClick,
    Modifier.widthIn(min = ICON_BUTTON_WIDTH),
    ButtonLook.Quiet,
    size
) { Icon(painterResource(icon), label, Modifier.size(IconSize.medium)) }
