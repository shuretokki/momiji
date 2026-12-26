package io.github.shuretokki.sonnet.gallery

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.appearance.Appearance
import io.github.shuretokki.sonnet.appearance.textPercents
import io.github.shuretokki.sonnet.design.ChoiceSetting
import io.github.shuretokki.sonnet.design.LinkSetting
import io.github.shuretokki.sonnet.design.PageTop
import io.github.shuretokki.sonnet.design.SettingGroup
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.StepSetting
import io.github.shuretokki.sonnet.design.Steps
import io.github.shuretokki.sonnet.design.SubPage
import io.github.shuretokki.sonnet.settings.SchemeSetting
import io.github.shuretokki.sonnet.shared.Dimens

private const val TEXT_STEP_PCT = 5

@Composable
internal fun GalleryApp() {
    var look by remember { mutableStateOf(Appearance()) }
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    val idx = open
    val back = { open = null }

    BackHandler(enabled = idx != null, onBack = back)
    SonnetTheme(look) {
        val page = SonnetTheme.colors.page
        Box(Modifier.fillMaxSize().background(page)) {
            if (idx == null) {
                ChapterList(look, { open = it }) { look = it }
            } else {
                ChapterPage(idx, back)
            }
        }
    }
}

@Composable
private fun ChapterList(
    appearance: Appearance,
    onOpen: (Int) -> Unit,
    onChange: (Appearance) -> Unit
) = Column(
    Modifier.fillMaxSize().safeDrawingPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = Dimens.spaceMd)
) {
    PageTop("Gallery")
    SettingGroup("Chapters", afterTitle = true) {
        chapters.forEachIndexed { idx, entry ->
            LinkSetting(entry.title, onClick = { onOpen(idx) })
        }
    }
    SettingGroup("Look") {
        ChoiceSetting(
            R.string.appearance_mode,
            R.array.modes,
            appearance.mode
        ) { onChange(appearance.copy(mode = it)) }
        ChoiceSetting(
            R.string.appearance_style,
            R.array.styles,
            appearance.style
        ) { onChange(appearance.copy(style = it)) }
        ChoiceSetting(
            R.string.appearance_corners,
            R.array.corners,
            appearance.corners
        ) { onChange(appearance.copy(corners = it)) }
        SchemeSetting(appearance) {
            onChange(appearance.copy(scheme = it))
        }
        val size = appearance.textPercent
        val steps = Steps(size, textPercents, TEXT_STEP_PCT) { "$it%" }
        StepSetting("Text size", steps) {
            onChange(appearance.copy(textPercent = it))
        }
    }
}

@Composable
private fun ChapterPage(idx: Int, onBack: () -> Unit) {
    val chapter = chapters[idx]
    val soft = SonnetTheme.colors.textSoft
    val t = SonnetTheme.text
    val outer = Arrangement.spacedBy(Dimens.spaceLg)
    val inner = Arrangement.spacedBy(Dimens.spaceSm)
    val title = Modifier.semantics { heading() }
    SubPage(chapter.title, onBack) {
        Column(verticalArrangement = outer) {
            for (demo in chapter.samples) {
                Column(verticalArrangement = inner) {
                    Text(demo.name, title, style = t.heading)
                    Text(demo.note, color = soft, style = t.note)
                    demo.content()
                }
            }
        }
    }
}
