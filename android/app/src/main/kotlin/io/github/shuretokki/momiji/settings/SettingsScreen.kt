package io.github.shuretokki.momiji.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.Scheme
import io.github.shuretokki.momiji.design.LinkSetting
import io.github.shuretokki.momiji.design.MenuRow
import io.github.shuretokki.momiji.design.MenuSetting
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.SearchField
import io.github.shuretokki.momiji.design.SettingGroup
import io.github.shuretokki.momiji.design.SettingNote
import io.github.shuretokki.momiji.design.SettingRow
import io.github.shuretokki.momiji.design.SubPage
import io.github.shuretokki.momiji.library.CheckRate
import io.github.shuretokki.momiji.reader.ReaderSettings
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show settings topics and search across indexed settings.
 *
 * A search replaces topic groups with matches. Selecting a match on
 * this page clears search and returns to topic groups.
 *
 * @param state Settings summaries, storage counts, and app version.
 * @param callbacks Actions for opening topics and changing settings.
 * @param onBack Action when a person taps Back.
 */
@Composable
internal fun SettingsScreen(
    state: SettingsState,
    callbacks: SettingsCallbacks,
    onBack: () -> Unit
) = SubPage(stringResource(R.string.settings), onBack) {
    val field = rememberTextFieldState()
    val focus = LocalFocusManager.current
    SearchField(field, stringResource(R.string.search_settings))
    val term = field.text.trim()
    if (term.isEmpty()) {
        Topics(state, callbacks)
    } else {
        SettingsMatches("$term", callbacks.onOpen) {
            focus.clearFocus()
            field.clearText()
        }
    }
}

@Composable
private fun Topics(state: SettingsState, callbacks: SettingsCallbacks) {
    val schemes = stringArrayResource(R.array.appearance_schemes)
    val plugins = state.pluginCount
    ReadingSettings(state.reader, callbacks.onOpen)
    SettingGroup(stringResource(R.string.app)) {
        LinkSetting(
            stringResource(R.string.appearance),
            { callbacks.onOpen(SettingsTopic.Appearance) },
            R.drawable.solar_palette,
            schemes[state.scheme.ordinal]
        )
        ChecksSetting(state.content.checks, callbacks.onChecks)
        LinkSetting(
            stringResource(R.string.plugins),
            { callbacks.onOpen(SettingsTopic.Plugins) },
            R.drawable.solar_puzzle,
            pluralStringResource(R.plurals.installed, plugins, plugins)
        )
    }
    DataSettings(state.content, callbacks)
    SettingGroup(stringResource(R.string.about)) {
        SettingRow(
            stringResource(R.string.version),
            icon = R.drawable.solar_info_circle
        ) { SettingNote(state.version) }
        SettingRow(
            stringResource(R.string.icons),
            icon = R.drawable.solar_gallery_wide
        ) { SettingNote(stringResource(R.string.icons_credit)) }
    }
}

@Composable
private fun ReadingSettings(
    reader: ReaderSettings,
    onOpen: (SettingsTopic) -> Unit
) {
    val layouts = stringArrayResource(R.array.reader_layouts)
    val width = reader.comic.widthPercent
    SettingGroup(stringResource(R.string.reading_now)) {
        LinkSetting(
            stringResource(R.string.reader),
            { onOpen(SettingsTopic.Reader) },
            R.drawable.solar_notebook_minimalistic,
            "${layouts[reader.layout.ordinal]}, ${reader.textSizeSp}"
        )
        LinkSetting(
            stringResource(R.string.comics),
            { onOpen(SettingsTopic.Comics) },
            R.drawable.solar_hamburger_menu,
            stringResource(R.string.comic_percent, width)
        )
    }
}

@Composable
private fun ChecksSetting(
    picked: CheckRate,
    onPick: (CheckRate) -> Unit
) {
    val names = stringArrayResource(R.array.check_rates)
    MenuSetting(
        stringResource(R.string.check_rate),
        names[picked.ordinal],
        R.drawable.solar_restart
    ) { close ->
        for (rate in CheckRate.entries) {
            MenuRow(
                names[rate.ordinal],
                {
                    close()
                    onPick(rate)
                },
                rate == picked
            )
        }
    }
}

@Composable
private fun DataSettings(
    content: ContentSettings,
    callbacks: SettingsCallbacks
) = Column {
    SettingGroup(stringResource(R.string.data)) {
        callbacks.libraryTransfer()
        ClearSettings(content.picturesSize, callbacks)
        LinkSetting(
            stringResource(R.string.hidden_novels),
            { callbacks.onOpen(SettingsTopic.HiddenNovels) },
            R.drawable.solar_notebook_bookmark,
            content.hiddenCount.toString()
        )
    }
    Text(
        stringResource(R.string.backup_note),
        Modifier.padding(Dimens.spaceXs, Dimens.spaceSm),
        color = MomijiTheme.colors.textSoft,
        style = MomijiTheme.text.label
    )
}

internal data class SettingsState(
    val reader: ReaderSettings,
    val scheme: Scheme,
    val content: ContentSettings,
    val pluginCount: Int,
    val version: String
)

internal data class ContentSettings(
    val checks: CheckRate,
    val hiddenCount: Int,
    val picturesSize: String
)

internal enum class SettingsTopic {
    Reader,
    Comics,
    Appearance,
    Plugins,
    HiddenNovels
}

internal class SettingsCallbacks(
    val onOpen: (SettingsTopic) -> Unit,
    val onChecks: (CheckRate) -> Unit,
    val onClearHistory: () -> Unit,
    val onClearPictures: () -> Unit,
    val libraryTransfer: @Composable () -> Unit
)
