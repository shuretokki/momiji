package io.github.shuretokki.momiji.source

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.KindLabel
import io.github.shuretokki.momiji.design.ComicLabel
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.shared.Dimens

internal enum class TitleLabelPlace {
    TileWithoutNote,
    TileWithNote,
    Row
}

internal data class TitleLabels(
    val look: KindLabel,
    val shownKind: ListedKind?,
    val place: TitleLabelPlace
) {
    val spokenKind get() = shownKind?.kind?.takeIf {
        it == TitleKind.Comic || look == KindLabel.Above
    }
}

/**
 * Apply a theme's format label preference to one title.
 *
 * @param shownKind Kind to label, or null if this filter is hidden.
 * @param place Title layout that determines where a label fits.
 * @return Label choices for this title's cover, name, and note.
 */
@Composable
@ReadOnlyComposable
internal fun titleLabels(
    shownKind: ListedKind?,
    place: TitleLabelPlace
) = TitleLabels(MomijiTheme.kindLabel, shownKind, place)

/**
 * Draw a cover with an optional label at its lower start corner.
 *
 * @param labels Active label look and kind for this title.
 * @param cover Content that draws this cover.
 */
@Composable
internal fun LabeledCover(
    labels: TitleLabels,
    cover: @Composable () -> Unit
) = Box {
    cover()
    if (labels.shownKind?.kind == TitleKind.Comic) {
        val mark = Modifier.align(Alignment.BottomStart)
            .padding(Dimens.spaceSm)
        when (labels.look) {
            KindLabel.Above, KindLabel.Beside -> Unit

            KindLabel.Word -> if (labels.place != TitleLabelPlace.Row) {
                ComicLabel(mark)
            }

            KindLabel.Icon -> ComicIcon(
                MomijiTheme.colors.text,
                mark.background(MomijiTheme.colors.raised, CircleShape)
                    .padding(Dimens.spaceXs).size(IconSize.small)
            )
        }
    }
}

/**
 * Show a title with any label that belongs beside or above its name.
 *
 * @param title Name displayed for this title.
 * @param labels Active label look and kind for this title.
 * @param style Typography for this name and size for its inline icon.
 * @param maxLines Maximum number of visible lines for this name.
 * @param modifier Layout for this name and its label.
 */
@Composable
internal fun LabeledName(
    title: String,
    labels: TitleLabels,
    style: TextStyle,
    maxLines: Int,
    modifier: Modifier = Modifier
) = Column(modifier) {
    AboveName(labels)
    Row(verticalAlignment = Alignment.CenterVertically) {
        KindPrefix(labels, beforeName = true, style)
        Text(
            title,
            Modifier.titleKindSemantics(title, labels.spokenKind),
            color = MomijiTheme.colors.text,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = style
        )
    }
}

/**
 * Show secondary text with any label that belongs beside this note.
 *
 * @param labels Active label look and kind for this title.
 * @param note Content that draws a chapter, count, or source name.
 */
@Composable
internal fun LabeledNote(
    labels: TitleLabels,
    note: @Composable () -> Unit
) = Row(verticalAlignment = Alignment.CenterVertically) {
    KindPrefix(labels, beforeName = false, MomijiTheme.text.label)
    note()
}

@Composable
private fun AboveName(labels: TitleLabels) {
    val shown = labels.shownKind ?: return
    val line = shown.kind != null || labels.place != TitleLabelPlace.Row
    when (labels.look) {
        KindLabel.Above -> if (line) {
            Text(
                kindText(shown.kind),
                Modifier.clearAndSetSemantics {},
                color = MomijiTheme.colors.action,
                maxLines = 1,
                minLines = 1,
                style = MomijiTheme.text.label
            )
        }

        KindLabel.Beside, KindLabel.Word, KindLabel.Icon -> Unit
    }
}

@Composable
private fun KindPrefix(
    labels: TitleLabels,
    beforeName: Boolean,
    style: TextStyle
) {
    if (labels.shownKind?.kind != TitleKind.Comic) return
    val tile = labels.place == TitleLabelPlace.TileWithoutNote
    val row = labels.place == TitleLabelPlace.Row
    when (labels.look) {
        KindLabel.Above, KindLabel.Icon -> Unit

        KindLabel.Beside -> if (beforeName == tile) {
            val size = with(LocalDensity.current) {
                style.fontSize.toDp()
            }
            ComicIcon(
                MomijiTheme.colors.textSoft,
                Modifier.padding(end = Dimens.spaceXs).size(size)
            )
        }

        KindLabel.Word -> if (!beforeName && row) {
            Text(
                stringResource(
                    R.string.kind_note_prefix,
                    kindText(TitleKind.Comic)
                ),
                Modifier.clearAndSetSemantics {},
                color = MomijiTheme.colors.textSoft,
                maxLines = 1,
                style = style
            )
        }
    }
}

@Composable
private fun ComicIcon(tint: Color, modifier: Modifier = Modifier) =
    Icon(
        painterResource(R.drawable.solar_gallery_wide),
        contentDescription = null,
        modifier = modifier,
        tint = tint
    )

@Composable
private fun Modifier.titleKindSemantics(
    title: String,
    kind: TitleKind?
): Modifier {
    if (kind == null) return this
    val label = kindText(kind)
    val name = stringResource(R.string.kind_title, title, label)
    return clearAndSetSemantics { text = AnnotatedString(name) }
}

@Composable
@ReadOnlyComposable
private fun kindText(kind: TitleKind?) = when (kind) {
    null -> ""
    TitleKind.Novel -> stringResource(R.string.kind_novel)
    TitleKind.Comic -> stringResource(R.string.kind_comic)
}
