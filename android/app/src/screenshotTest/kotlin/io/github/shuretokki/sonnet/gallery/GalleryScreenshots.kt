package io.github.shuretokki.sonnet.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.android.tools.screenshot.PreviewTest
import io.github.shuretokki.sonnet.appearance.Appearance
import io.github.shuretokki.sonnet.appearance.Mode
import io.github.shuretokki.sonnet.appearance.Style
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

private const val PHONE = "spec:width=392dp,height=850dp,dpi=240"

private val looks = mapOf(
    "dark" to Appearance(Mode.Dark),
    "light" to Appearance(Mode.Light, Style.Soft),
    "large" to Appearance(Mode.Dark, textPercent = 140)
)

internal class Shot(
    val name: String,
    val look: Appearance,
    val sample: Sample
)

internal class Shots : PreviewParameterProvider<Shot> {
    private val all = looks.flatMap { (look, appearance) ->
        chapters.flatMap { it.samples }.map {
            Shot("${it.name.replace(' ', '-')}-$look", appearance, it)
        }
    }
    override val values = all.asSequence()

    override fun getDisplayName(index: Int) = all[index].name
}

@PreviewTest
@Preview(device = PHONE)
@Composable
internal fun GallerySample(@PreviewParameter(Shots::class) shot: Shot) =
    SonnetTheme(shot.look) {
        val page = SonnetTheme.colors.page
        Column(
            Modifier.fillMaxWidth().background(page)
                // our pages scroll. a wrapping row drops lines without room.
                .wrapContentHeight(unbounded = true)
                .padding(Dimens.spaceMd),
            Arrangement.spacedBy(Dimens.spaceSm)
        ) { shot.sample.content() }
    }
