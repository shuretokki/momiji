package io.github.shuretokki.sonnet.gallery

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
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.CapsuleBone
import io.github.shuretokki.sonnet.design.CoverBone
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.LocalNoticeBar
import io.github.shuretokki.sonnet.design.News
import io.github.shuretokki.sonnet.design.Notice
import io.github.shuretokki.sonnet.design.NoticeBar
import io.github.shuretokki.sonnet.design.NoticeHost
import io.github.shuretokki.sonnet.design.Notices
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.TextBone
import io.github.shuretokki.sonnet.design.pulse
import io.github.shuretokki.sonnet.shared.Dimens

private val boneSize = Modifier.width(96.dp)

internal val stateSamples = listOf(
    Sample(
        "Skeletons",
        "A first load, in a shape close to what will appear."
    ) {
        Column(Modifier.pulse(), Arrangement.spacedBy(Dimens.spaceSm)) {
            TextBone(SonnetTheme.text.body, boneSize)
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
            EmptyNotice(R.drawable.ph_books, "Library", "No novels.")
            EmptyNotice(R.drawable.ph_books, "No chapters", note) {
                SonnetButton("Retry", { tried = true })
            }
        }
    },
    Sample(
        "NoticeHost",
        "Result of an action. One message shows at a time."
    ) { Messages() }
)

@Composable
private fun Messages() {
    val queue = remember { Notices() }
    val scope = rememberCoroutineScope()
    val bar = remember(scope) { NoticeBar(scope) {} }
    val posts = listOf(
        Notice(R.string.added_saved, R.drawable.ph_check),
        Notice(R.string.removed_saved, R.drawable.ph_x, News.Removed),
        Notice(R.string.save_failed, R.drawable.ph_x, News.Failed)
    )
    CompositionLocalProvider(LocalNoticeBar provides bar) {
        Column(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            NoticeHost(queue)
            for (msg in posts) {
                SonnetButton(msg.tone.name, { queue.show(msg) })
            }
        }
    }
}
