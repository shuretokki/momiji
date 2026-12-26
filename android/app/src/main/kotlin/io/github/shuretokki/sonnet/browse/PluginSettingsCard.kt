package io.github.shuretokki.sonnet.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.AnchoredMenu
import io.github.shuretokki.sonnet.design.EntryField
import io.github.shuretokki.sonnet.design.FieldKeyboard
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.MenuRow
import io.github.shuretokki.sonnet.design.RowSize
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.SwitchSetting
import io.github.shuretokki.sonnet.design.cardRow
import io.github.shuretokki.sonnet.design.pressRow
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.PluginSetting
import io.github.shuretokki.sonnet.plugin.SettingValue
import io.github.shuretokki.sonnet.plugin.settingBoolean
import io.github.shuretokki.sonnet.plugin.settingText
import io.github.shuretokki.sonnet.shared.Dimens
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive

private const val TYPING_PAUSE_MS = 600L

/** Show a plugin's settings, or nothing when it has none. */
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
    SettingRows(settings, SavedSettings(plugin.settings), modifier) {
            key,
            value
        ->
        val _ = scope.launch { preferences.save(plugin, key, value) }
    }
}

@Composable
private fun SettingRows(
    settings: PluginSettings,
    saved: SavedSettings,
    modifier: Modifier = Modifier,
    onSave: (key: String, value: SettingValue) -> Unit
) = Column(modifier) {
    val last = settings.entries.size - 1
    for ((i, entry) in settings.entries.entries.withIndex()) {
        val (key, setting) = entry
        SettingRow(
            setting,
            saved.values[key],
            Modifier.cardRow(i == 0, i == last)
        ) { onSave(key, it) }
    }
}

@Composable
private fun SettingRow(
    setting: PluginSetting,
    saved: SettingValue?,
    modifier: Modifier = Modifier,
    onSave: (SettingValue) -> Unit
) = when (setting) {
    is PluginSetting.Switch -> SwitchSetting(
        setting.label,
        saved?.settingBoolean() ?: setting.value,
        modifier,
        line = false
    ) { onSave(JsonPrimitive(it)) }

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
}) { close ->
    for (opt in setting.options) {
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
    val c = SonnetTheme.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = RowSize.plain)
            .pressRow(onClick = onClick)
            .padding(Dimens.spaceMd, Dimens.spaceSm),
        Arrangement.spacedBy(Dimens.spaceSm),
        Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = c.text,
                style = SonnetTheme.text.setting
            )
            Text(
                picked,
                color = c.textSoft,
                style = SonnetTheme.text.note
            )
        }
        Icon(
            painterResource(R.drawable.ph_caret_down),
            null,
            Modifier.size(IconSize.medium),
            c.textSoft
        )
    }
}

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
