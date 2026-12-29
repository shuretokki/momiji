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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.KindLabel
import io.github.shuretokki.momiji.design.ComicLabel
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.LocalKindLabel
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.shared.Dimens

internal enum class TitleLabelPlace {
    TileWithoutNote,
    TileWithNote,
    Row,
    TextRow,
    Heading,
    DetailHeading
}

internal data class TitleLabels(
    val look: KindLabel,
    val kind: TitleKind?,
    val place: TitleLabelPlace,
    val color: Color = Color.Unspecified
) {
    val spokenKind get() = kind?.takeIf {
        it == TitleKind.Comic || look == KindLabel.Above
    }
    val isHeading get() = place == TitleLabelPlace.Heading ||
        place == TitleLabelPlace.DetailHeading

    /**
     * Select a comic label style for a name or note.
     *
     * @param beforeName Whether this position is before a title name.
     * @return Label style, or null when this position excludes its style.
     */
    fun prefixLook(beforeName: Boolean): KindLabel? = when (place) {
        TitleLabelPlace.TileWithoutNote ->
            KindLabel.Beside.takeIf { beforeName && it == look }

        TitleLabelPlace.TileWithNote ->
            KindLabel.Beside.takeIf { !beforeName && it == look }

        TitleLabelPlace.Row ->
            look.takeIf { !beforeName && it != KindLabel.Icon }

        TitleLabelPlace.TextRow -> look.takeIf { beforeName }

        TitleLabelPlace.Heading,
        TitleLabelPlace.DetailHeading -> look.takeIf { !beforeName }
    }
}

/**
 * Apply a theme's format label preference to one title.
 *
 * @param kind Format of this title.
 * @param place Title layout that determines where a label fits.
 * @param color Foreground for a colored surface. An unspecified color
 *     uses theme colors.
 * @return Label options with a kind only when format labels are enabled.
 */
@Composable
@ReadOnlyComposable
internal fun titleLabels(
    kind: TitleKind,
    place: TitleLabelPlace,
    color: Color = Color.Unspecified
): TitleLabels {
    val style = LocalKindLabel.current
    return TitleLabels(
        style.look,
        kind.takeIf { style.enabled },
        place,
        color
    )
}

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
    if (labels.kind == TitleKind.Comic) {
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
 * Show a title with its format label when enabled.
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
            Modifier.titleKindSemantics(title, labels),
            color = labels.color.or(MomijiTheme.colors.text),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = style
        )
    }
    if (labels.place == TitleLabelPlace.DetailHeading) {
        KindPrefix(labels, beforeName = false, MomijiTheme.text.label)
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
    val kind = labels.kind ?: return
    if (labels.look == KindLabel.Above) {
        Text(
            kindText(kind),
            Modifier.clearAndSetSemantics {},
            color = labels.color.or(MomijiTheme.colors.action),
            maxLines = 1,
            minLines = 1,
            style = MomijiTheme.text.label
        )
    }
}

@Composable
private fun KindPrefix(
    labels: TitleLabels,
    beforeName: Boolean,
    style: TextStyle
) {
    if (labels.kind != TitleKind.Comic) return
    val row = labels.place == TitleLabelPlace.TextRow
    val noteStyle = if (row) MomijiTheme.text.label else style
    val color = labels.color.or(MomijiTheme.colors.textSoft)
    when (labels.prefixLook(beforeName)) {
        KindLabel.Above, null -> Unit

        KindLabel.Beside, KindLabel.Icon -> {
            val size = with(LocalDensity.current) {
                noteStyle.fontSize.toDp()
            }
            ComicIcon(
                color,
                Modifier.padding(end = Dimens.spaceXs).size(size)
            )
        }

        KindLabel.Word -> {
            val comic = kindText(TitleKind.Comic)
            val label = when (labels.place) {
                TitleLabelPlace.DetailHeading -> comic
                else -> stringResource(R.string.kind_note_prefix, comic)
            }
            Text(
                label,
                Modifier.clearAndSetSemantics {},
                color = color,
                maxLines = 1,
                style = noteStyle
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
    labels: TitleLabels
): Modifier {
    val kind = labels.spokenKind
    if (kind == null) {
        return if (labels.isHeading) semantics { heading() } else this
    }
    val label = kindText(kind)
    val name = stringResource(R.string.kind_title, title, label)
    return clearAndSetSemantics {
        if (labels.isHeading) heading()
        text = AnnotatedString(name)
    }
}

private fun Color.or(fallback: Color) =
    if (this == Color.Unspecified) fallback else this

@Composable
@ReadOnlyComposable
private fun kindText(kind: TitleKind) = when (kind) {
    TitleKind.Novel -> stringResource(R.string.kind_novel)
    TitleKind.Comic -> stringResource(R.string.kind_comic)
}
