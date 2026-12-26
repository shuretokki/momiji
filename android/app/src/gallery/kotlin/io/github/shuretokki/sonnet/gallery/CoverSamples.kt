package io.github.shuretokki.sonnet.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.design.COVER_RATIO
import io.github.shuretokki.sonnet.design.PluginIcon
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.glassRim
import io.github.shuretokki.sonnet.design.titleCover
import io.github.shuretokki.sonnet.shared.Dimens

private val coverSize = Modifier.width(88.dp).aspectRatio(COVER_RATIO)

internal val coverSamples = listOf(
    Sample(
        "titleCover",
        "Any novel without a picture. Its color follows its title."
    ) {
        val title = "Letters from a Lighthouse Beyond Seven Winter Seas"
        FlowRow(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            for (name in listOf("Lanterns", "Flint", "Reeds", title)) {
                Box(coverSize.titleCover(name))
            }
        }
    },
    Sample(
        "glassRim",
        "Covers only. Cards and buttons use outlined instead."
    ) {
        val glass = coverSize.glassRim(SonnetTheme.shapes.medium)
        Box(glass.titleCover("Lanterns"))
    },
    Sample("PluginIcon", "Show a plugin by its icon or first letter.") {
        val mod = Modifier.width(Dimens.spaceXl).aspectRatio(1f)
        PluginIcon("Lantern Library", "", mod)
    }
)
