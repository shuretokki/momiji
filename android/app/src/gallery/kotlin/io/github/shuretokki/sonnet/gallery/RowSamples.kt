package io.github.shuretokki.sonnet.gallery

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ActionRow
import io.github.shuretokki.sonnet.design.LinkSetting
import io.github.shuretokki.sonnet.design.MenuRow
import io.github.shuretokki.sonnet.design.MenuSetting
import io.github.shuretokki.sonnet.design.SettingGroup
import io.github.shuretokki.sonnet.design.SettingNote
import io.github.shuretokki.sonnet.design.SettingRow
import io.github.shuretokki.sonnet.design.SettingsGroup
import io.github.shuretokki.sonnet.design.SettingsRow
import io.github.shuretokki.sonnet.design.StepSetting
import io.github.shuretokki.sonnet.design.Steps
import io.github.shuretokki.sonnet.design.SwitchRow
import io.github.shuretokki.sonnet.design.SwitchSetting
import io.github.shuretokki.sonnet.design.cardRow
import io.github.shuretokki.sonnet.shared.Dimens

internal val rowSamples = listOf(
    Sample(
        "SettingGroup",
        "Settings that belong together. Each row ends with one " +
            "control."
    ) { ReadingSettings() },
    Sample(
        "SettingsGroup",
        "Older version. Use SettingGroup rows instead."
    ) {
        var dense by remember { mutableStateOf(false) }
        SettingsGroup {
            SettingsRow(R.drawable.ph_books, "Size", { dense = !dense })
            SwitchRow("Compact rows", dense) { dense = it }
        }
    },
    Sample(
        "ActionRow",
        "One action in a sheet. Use MenuRow inside a menu."
    ) {
        var saved by remember { mutableStateOf(false) }
        val label = if (saved) "Remove bookmark" else "Add bookmark"
        ActionRow(R.drawable.ph_books, label, { saved = !saved })
    },
    Sample("cardRow", "Rows of a long list that look like one card.") {
        val names = listOf("Lanterns", "Salt Orchard", "Moth Atlas")
        Column {
            for ((idx, title) in names.withIndex()) {
                val mod = Modifier.cardRow(idx == 0, idx == 2)
                Text(title, mod.fillMaxWidth().padding(Dimens.spaceMd))
            }
        }
    }
)

@Composable
private fun ReadingSettings() {
    var wide by remember { mutableStateOf(false) }
    var count by remember { mutableStateOf(1) }
    var theme by remember { mutableStateOf("System") }
    SettingGroup("Reading") {
        SettingRow("Shelf") { SettingNote("Paper Lanterns") }
        SwitchSetting("Wide margins", wide) { wide = it }
        StepSetting("Columns", Steps(count, 1..2)) { count = it }
        MenuSetting("Theme", theme, R.drawable.ph_book_open) { close ->
            for (name in listOf("System", "Light")) {
                MenuRow(name, selected = theme == name, onClick = {
                    theme = name
                    close()
                })
            }
        }
        LinkSetting("Reading history", { wide = !wide })
    }
}
