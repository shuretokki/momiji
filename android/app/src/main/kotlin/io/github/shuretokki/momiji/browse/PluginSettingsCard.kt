package io.github.shuretokki.momiji.browse

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.AnchoredMenu
import io.github.shuretokki.momiji.design.EntryField
import io.github.shuretokki.momiji.design.FieldKeyboard
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MenuRow
import io.github.shuretokki.momiji.design.MenuRows
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.SwitchSetting
import io.github.shuretokki.momiji.design.cardRow
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.PluginSetting
import io.github.shuretokki.momiji.plugin.SettingValue
import io.github.shuretokki.momiji.plugin.settingBoolean
import io.github.shuretokki.momiji.plugin.settingText
import io.github.shuretokki.momiji.shared.Dimens
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive

/**
 * Show a plugin's settings, or nothing when it has none.
 *
 * Shows nothing during loading or when settings cannot load.
 *
 * @param plugin Installed plugin whose settings appear.
 * @param preferences Loads these settings and saves each change.
 * @param modifier Layout for this card.
 */
@Composable
internal fun PluginSettingsCard(
    plugin: InstalledPlugin,
    preferences: PluginPreferences,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val settings by produceState(
        PluginSettings(),
        plugin.listUrl,
        plugin.id
    ) { value = preferences.load(plugin) }
    if (settings.entries.isEmpty()) return
    SettingRows(
        settings,
        SavedSettings(plugin.settings),
        onSave = { key, value ->
            val _ = scope.launch {
                preferences.save(plugin, key, value)
            }
        },
        modifier = modifier
    )
}

@Composable
private fun SettingRows(
    settings: PluginSettings,
    saved: SavedSettings,
    onSave: (key: String, value: SettingValue) -> Unit,
    modifier: Modifier = Modifier
) = Column(modifier) {
    val last = settings.entries.size - 1
    for ((i, entry) in settings.entries.entries.withIndex()) {
        val (key, setting) = entry
        SettingRow(
            setting,
            saved.values[key],
            onSave = { onSave(key, it) },
            modifier = Modifier.cardRow(i == 0, i == last)
        )
    }
}

@Composable
private fun SettingRow(
    setting: PluginSetting,
    saved: SettingValue?,
    onSave: (SettingValue) -> Unit,
    modifier: Modifier = Modifier
) = when (setting) {
    is PluginSetting.Switch -> SwitchSetting(
        setting.label,
        saved?.settingBoolean() ?: setting.value,
        onChange = { onSave(JsonPrimitive(it)) },
        modifier = modifier,
        line = false
    )

    is PluginSetting.Select -> SelectRow(
        setting,
        saved?.settingText() ?: setting.value,
        modifier
    ) { onSave(JsonPrimitive(it)) }

    is PluginSetting.Text -> TextRow(
        setting.label,
        saved?.settingText() ?: setting.value,
        modifier
    ) { onSave(JsonPrimitive(it)) }
}

@Composable
private fun SelectRow(
    setting: PluginSetting.Select,
    picked: String,
    modifier: Modifier = Modifier,
    onPick: (String) -> Unit
) = AnchoredMenu({ open ->
    val label = setting.options.find { it.value == picked }?.label
    SelectLine(setting.label, label ?: picked, open, modifier)
}, title = setting.label) { close ->
    MenuRows(setting.options) { opt ->
        MenuRow(
            opt.label,
            {
                close()
                onPick(opt.value)
            },
            opt.value == picked
        )
    }
}

@Composable
private fun SelectLine(
    title: String,
    picked: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MomijiTheme.colors
    PressRow(onClick, modifier.heightIn(min = RowSize.plain)) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = c.text,
                style = MomijiTheme.text.setting
            )
            Text(
                picked,
                color = c.textSoft,
                style = MomijiTheme.text.note
            )
        }
        Icon(
            painterResource(R.drawable.solar_alt_arrow_down),
            null,
            Modifier.size(IconSize.medium),
            c.textSoft
        )
    }
}

private const val TYPING_PAUSE_MS = 600L

@OptIn(FlowPreview::class)
@Composable
private fun TextRow(
    label: String,
    text: String,
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit
) {
    val field = rememberTextFieldState(text)
    val save by rememberUpdatedState(onChange)
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.drop(1)
            .debounce(TYPING_PAUSE_MS).collect { save(it) }
    }
    val type = if (label.contains("password", ignoreCase = true)) {
        KeyboardType.Password
    } else {
        KeyboardType.Text
    }
    EntryField(
        field,
        label,
        modifier.padding(Dimens.spaceMd, Dimens.spaceSm),
        FieldKeyboard(type = type) { save(field.text.toString()) }
    )
}
