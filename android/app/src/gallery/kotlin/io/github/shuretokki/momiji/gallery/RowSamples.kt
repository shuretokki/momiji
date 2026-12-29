package io.github.shuretokki.momiji.gallery

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ActionRow
import io.github.shuretokki.momiji.design.LinkSetting
import io.github.shuretokki.momiji.design.MenuRow
import io.github.shuretokki.momiji.design.MenuRows
import io.github.shuretokki.momiji.design.MenuSetting
import io.github.shuretokki.momiji.design.SettingGroup
import io.github.shuretokki.momiji.design.SettingNote
import io.github.shuretokki.momiji.design.SettingRow
import io.github.shuretokki.momiji.design.StepSetting
import io.github.shuretokki.momiji.design.Steps
import io.github.shuretokki.momiji.design.SwitchSetting
import io.github.shuretokki.momiji.design.cardRow
import io.github.shuretokki.momiji.shared.Dimens

internal val rowSamples = listOf(
    Sample(
        "SettingGroup",
        "Settings that belong together. Each row ends with one " +
            "control."
    ) { ReadingSettings() },
    Sample(
        "ActionRow",
        "One action in a sheet. Use MenuRow inside a menu."
    ) {
        var saved by remember { mutableStateOf(false) }
        val label = if (saved) "Remove bookmark" else "Add bookmark"
        ActionRow(
            R.drawable.solar_notebook_bookmark,
            label,
            { saved = !saved }
        )
        ActionRow(R.drawable.solar_notebook_bookmark, label, null)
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
    var count by remember { mutableIntStateOf(1) }
    var theme by remember { mutableStateOf("System") }
    SettingGroup("Reading") {
        SettingRow("Shelf") { SettingNote("Paper Lanterns") }
        SwitchSetting("Wide margins", wide, onChange = { wide = it })
        SwitchSetting("Wide margins", wide, onChange = null)
        StepSetting("Columns", Steps(count, 1..2)) { count = it }
        MenuSetting(
            "Theme",
            theme,
            R.drawable.solar_notebook_minimalistic
        ) { close ->
            MenuRows(listOf("System", "Light")) { name ->
                MenuRow(
                    name,
                    onClick = {
                        theme = name
                        close()
                    },
                    selected = theme == name
                )
            }
        }
        LinkSetting("Reading history", { wide = !wide })
        LinkSetting("Reading history", null)
    }
}
