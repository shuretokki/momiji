package io.github.shuretokki.momiji.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.KindLabel
import io.github.shuretokki.momiji.design.COVER_RATIO
import io.github.shuretokki.momiji.design.LocalKindLabel
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PluginIcon
import io.github.shuretokki.momiji.design.TitleLabelStyle
import io.github.shuretokki.momiji.design.glassRim
import io.github.shuretokki.momiji.design.loadingCoverBrush
import io.github.shuretokki.momiji.design.titleCover
import io.github.shuretokki.momiji.library.SoftNote
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.LabeledCover
import io.github.shuretokki.momiji.source.LabeledName
import io.github.shuretokki.momiji.source.LabeledNote
import io.github.shuretokki.momiji.source.TitleLabelPlace
import io.github.shuretokki.momiji.source.titleLabels

private val coverSize = Modifier.width(88.dp).aspectRatio(COVER_RATIO)

internal val coverSamples = listOf(
    Sample(
        "titleCover",
        "Any title without a picture. Its color follows its name."
    ) {
        val title = "Letters from a Lighthouse Beyond Seven Winter Seas"
        FlowRow(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            for (name in listOf("Lanterns", "Flint", "Reeds", title)) {
                Box(coverSize.titleCover(name))
            }
        }
    },
    Sample(
        "loadingCoverBrush",
        "Tint a waiting cover with a sampled color. Use white text."
    ) {
        Box(coverSize.background(loadingCoverBrush(0xFF61436D.toInt())))
    },
    Sample(
        "glassRim",
        "Covers only. Cards and buttons use outlined instead."
    ) {
        val glass = coverSize.glassRim(MomijiTheme.shapes.medium)
        Box(glass.titleCover("Lanterns"))
    },
    Sample("PluginIcon", "Show a plugin by its icon or first letter.") {
        val mod = Modifier.width(Dimens.spaceXl).aspectRatio(1f)
        PluginIcon("Lantern Library", "", mod)
    },
    Sample("Above name", "Put a known format above a title.") {
        LabelSample(KindLabel.Above)
    },
    Sample("Beside chapter", "Put a comic icon beside a note.") {
        LabelSample(KindLabel.Beside)
    },
    Sample("ComicLabel", "Put Comic on a cover.") {
        LabelSample(KindLabel.Word)
    },
    Sample("Icon on cover", "Mark a comic cover with a round icon.") {
        LabelSample(KindLabel.Icon)
    }
)

@Composable
private fun LabelSample(look: KindLabel) = CompositionLocalProvider(
    LocalKindLabel provides TitleLabelStyle(look, enabled = true)
) {
    val labels = titleLabels(
        TitleKind.Comic,
        TitleLabelPlace.TileWithNote
    )
    val title = "Lanterns"
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)) {
        LabeledCover(labels) { Box(coverSize.titleCover(title)) }
        LabeledName(title, labels, MomijiTheme.text.note, maxLines = 1)
        LabeledNote(labels, hasChapter = true) {
            SoftNote(stringResource(R.string.chapter_number, "1"))
        }
    }
}
