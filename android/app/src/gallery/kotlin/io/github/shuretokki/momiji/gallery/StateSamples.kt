package io.github.shuretokki.momiji.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.CapsuleBone
import io.github.shuretokki.momiji.design.CoverBone
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.LocalNoticeBar
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.News
import io.github.shuretokki.momiji.design.Notice
import io.github.shuretokki.momiji.design.NoticeBar
import io.github.shuretokki.momiji.design.NoticeHost
import io.github.shuretokki.momiji.design.Notices
import io.github.shuretokki.momiji.design.TextBone
import io.github.shuretokki.momiji.design.pulse
import io.github.shuretokki.momiji.library.EmptyKind
import io.github.shuretokki.momiji.shared.Dimens

private val boneSize = Modifier.width(96.dp)

internal val stateSamples = listOf(
    Sample(
        "Skeletons",
        "A first load, in a shape close to what will appear."
    ) {
        Column(Modifier.pulse(), Arrangement.spacedBy(Dimens.spaceSm)) {
            TextBone(MomijiTheme.text.body, boneSize)
            CapsuleBone(boneSize)
            CoverBone(boneSize)
        }
    },
    Sample(
        "EmptyNotice",
        "A page with nothing to show. Say why, and offer a next step."
    ) {
        var tried by remember { mutableStateOf(false) }
        val note = if (tried) "Still empty." else "Try again."
        Column(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            EmptyNotice(
                R.drawable.solar_notebook_bookmark,
                "Library",
                stringResource(R.string.library_empty_note)
            )
            EmptyNotice(
                R.drawable.solar_notebook_bookmark,
                "No chapters",
                note
            ) {
                MomijiButton("Retry", { tried = true })
            }
        }
    },
    Sample(
        "NoticeHost",
        "Result of an action. One message shows at a time."
    ) { Messages() },
    Sample("EmptyKind", "Offer All when no titles match a format.") {
        EmptyKind {}
    }
)

@Composable
private fun Messages() {
    val queue = remember { Notices() }
    val scope = rememberCoroutineScope()
    val bar = remember(scope) { NoticeBar(scope) {} }
    val posts = listOf(
        Notice(R.string.added_saved, R.drawable.solar_check),
        Notice(
            R.string.removed_saved,
            R.drawable.solar_close,
            News.Removed
        ),
        Notice(
            R.string.save_failed,
            R.drawable.solar_close,
            News.Failed
        )
    )
    CompositionLocalProvider(LocalNoticeBar provides bar) {
        Column(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            NoticeHost(queue)
            for (msg in posts) {
                MomijiButton(msg.tone.name, { queue.show(msg) })
            }
        }
    }
}
