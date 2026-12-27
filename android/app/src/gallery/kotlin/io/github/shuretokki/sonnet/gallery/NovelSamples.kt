package io.github.shuretokki.sonnet.gallery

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
import io.github.shuretokki.sonnet.design.CoverSize
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.library.PinMark
import io.github.shuretokki.sonnet.library.Shelf
import io.github.shuretokki.sonnet.library.ShelfTile
import io.github.shuretokki.sonnet.library.SoftNote
import io.github.shuretokki.sonnet.plugin.NovelPath
import io.github.shuretokki.sonnet.plugin.SiteFailed
import io.github.shuretokki.sonnet.plugin.SourceBroken
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.routes.NovelPage
import io.github.shuretokki.sonnet.shared.Dimens
import io.github.shuretokki.sonnet.sourceui.NovelTile
import io.github.shuretokki.sonnet.sourceui.ProblemNotice

private val novels = listOf("Paper Lanterns", "A Map of Winter Reeds")
    .map {
        NovelPage(SourceKey("", "gallery"), NovelPath(it), it, null)
    }
private val sampleGap = Arrangement.spacedBy(Dimens.spaceSm)

internal val novelSamples = listOf(
    Sample(
        "NovelTile",
        "A novel in a grid, such as search results. Use ShelfTile " +
            "on a shelf."
    ) {
        var open by remember { mutableStateOf(false) }
        Column(Modifier.width(CoverSize.tile), sampleGap) {
            NovelTile(null, novels.first().name, { open = !open })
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
        val title = if (more) "All saved novels" else "Saved novels"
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
        "A pinned novel, and soft text below a title."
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
            listOf(SiteFailed("Offline"), SourceBroken("Novel missing"))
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
