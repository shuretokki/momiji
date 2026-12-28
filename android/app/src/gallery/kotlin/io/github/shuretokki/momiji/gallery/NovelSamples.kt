package io.github.shuretokki.momiji.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.CoverSize
import io.github.shuretokki.momiji.design.keyedItems
import io.github.shuretokki.momiji.library.PinMark
import io.github.shuretokki.momiji.library.Shelf
import io.github.shuretokki.momiji.library.ShelfTile
import io.github.shuretokki.momiji.library.SoftNote
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SiteFailed
import io.github.shuretokki.momiji.plugin.SourceBroken
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.NovelTile
import io.github.shuretokki.momiji.source.ProblemNotice

private val novels = listOf("Paper Lanterns", "A Map of Winter Reeds")
    .map {
        NovelPage(SourceKey("", "gallery"), NovelPath(it), it, null)
    }
private val sampleGap = Arrangement.spacedBy(Dimens.spaceSm)

internal val novelSamples = listOf(
    Sample(
        "NovelTile",
        "A title in a grid, such as search results. Use ShelfTile " +
            "on a shelf."
    ) {
        var open by remember { mutableStateOf(false) }
        Column(Modifier.width(CoverSize.tile), sampleGap) {
            val novel = novels.first()
            NovelTile(NovelLink(novel.name, novel.path), novel.source, {
                open = !open
            })
            if (open) SoftNote("Opened")
        }
    },
    Sample(
        "Shelf and ShelfHeading",
        "One named row that scrolls sideways. Add View all when more " +
            "exist."
    ) {
        var more by remember { mutableStateOf(false) }
        var path by remember { mutableStateOf<NovelPath?>(null) }
        val title = if (more) {
            stringResource(R.string.all_novels)
        } else {
            "Saved titles"
        }
        val flip = { more = !more }
        Shelf(title, Modifier.fillMaxWidth(), onMore = flip) {
            keyedItems(novels, { it.path.text }) { novel ->
                ShelfTile(novel, { path = novel.path }) {
                    if (path == novel.path) SoftNote("Opened")
                }
            }
        }
    },
    Sample(
        "PinMark and SoftNote",
        "A pinned title with soft text below its name."
    ) {
        Row(horizontalArrangement = sampleGap) {
            PinMark()
            SoftNote("Paper Lanterns · Chapter one")
        }
    },
    Sample(
        "ProblemNotice",
        "A source failed. It picks its words from an error."
    ) {
        val cases = remember {
            listOf(SiteFailed("Offline"), SourceBroken("Title missing"))
        }
        var tries by remember { mutableIntStateOf(0) }
        Column(verticalArrangement = sampleGap) {
            for (err in cases) {
                ProblemNotice(err, "Paper Lanterns", { tries++ }, {})
            }
            if (tries > 0) SoftNote("Retries: $tries")
        }
    }
)
