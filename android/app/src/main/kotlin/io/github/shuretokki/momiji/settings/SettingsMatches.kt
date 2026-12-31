package io.github.shuretokki.momiji.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.LinkSetting
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.SettingGroup
import io.github.shuretokki.momiji.design.SpokenStatus
import io.github.shuretokki.momiji.design.searchResultText
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Group search results by settings page, matching names or page titles.
 *
 * Match without regard to letter case. Announce how many results
 * appear, and show a message if none match.
 *
 * @param term Search text. An empty term matches every indexed setting.
 * @param onOpen Action that receives a result's settings topic.
 * @param onShowSettings Action for a result on Settings itself.
 */
@Composable
internal fun SettingsMatches(
    term: String,
    onOpen: (SettingsTopic) -> Unit,
    onShowSettings: () -> Unit
) {
    val matches = topicSettings.mapNotNull { (topic, ids) ->
        val page = stringResource(topic.label)
        val names = ids.map { stringResource(it) }.filter {
            it.contains(term, true) || page.contains(term, true)
        }
        if (names.isEmpty()) null else Triple(topic, page, names)
    }
    for ((topic, page, names) in matches) {
        val open = topic?.let { { onOpen(it) } } ?: onShowSettings
        SettingGroup(page) {
            for (name in names) LinkSetting(name, open)
        }
    }
    val found = matches.sumOf { (_, _, names) -> names.size }
    SpokenStatus(searchResultText(found))
    if (found == 0) {
        Text(
            stringResource(R.string.search_misses),
            Modifier.fillMaxWidth().padding(Dimens.spaceXl),
            color = MomijiTheme.colors.textSoft,
            textAlign = TextAlign.Center,
            style = MomijiTheme.text.note
        )
    }
}

private val sharedReadingSettings = listOf(
    R.string.next_chapter,
    R.string.full_screen,
    R.string.keep_screen_on,
    R.string.volume_keys
)

internal val topicSettings = mapOf<SettingsTopic?, List<Int>>(
    SettingsTopic.Reader to listOf(
        R.string.font,
        R.string.text_size,
        R.string.alignment,
        R.string.bold_word_starts,
        R.string.line_spacing,
        R.string.paragraph_spacing,
        R.string.letter_spacing,
        R.string.margins,
        R.string.background,
        R.string.colour,
        R.string.color_strength,
        R.string.brightness,
        R.string.reading_layout,
        R.string.place_and_time
    ) + sharedReadingSettings,
    SettingsTopic.Comics to listOf(
        R.string.comic_page_width,
        R.string.comic_picture_gap,
        R.string.comic_color,
        R.string.comic_dim
    ) + sharedReadingSettings,
    SettingsTopic.Appearance to listOf(
        R.string.appearance_mode,
        R.string.appearance_style,
        R.string.appearance_corners,
        R.string.colour,
        R.string.highlight_surfaces,
        R.string.black_background,
        R.string.cover_quality,
        R.string.launcher_icon,
        R.string.font,
        R.string.text_size,
        R.string.continue_in_navigation,
        R.string.start_page,
        R.string.home_top,
        R.string.kind_label,
        R.string.less_motion,
        R.string.vibration
    ),
    null to listOf(
        R.string.check_rate,
        R.string.library_export,
        R.string.library_import,
        R.string.clear_pictures,
        R.string.clear_history
    ),
    SettingsTopic.Plugins to listOf(
        R.string.plugins_lists,
        R.string.health_check_all
    )
)

@get:StringRes
internal val SettingsTopic?.label
    get() = when (this) {
        SettingsTopic.Reader -> R.string.reader
        SettingsTopic.Comics -> R.string.comics
        SettingsTopic.Appearance -> R.string.appearance
        SettingsTopic.Plugins -> R.string.plugins
        SettingsTopic.HiddenNovels -> R.string.hidden_novels
        SettingsTopic.About -> R.string.about
        null -> R.string.settings
    }
