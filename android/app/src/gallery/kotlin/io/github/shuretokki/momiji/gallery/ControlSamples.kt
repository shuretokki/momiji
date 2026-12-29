package io.github.shuretokki.momiji.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R.drawable
import io.github.shuretokki.momiji.R.string
import io.github.shuretokki.momiji.design.BusyButton
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.CountBadge
import io.github.shuretokki.momiji.design.EntryField
import io.github.shuretokki.momiji.design.FieldState
import io.github.shuretokki.momiji.design.IconCapsule
import io.github.shuretokki.momiji.design.LinkRow
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiIconButton
import io.github.shuretokki.momiji.design.PageChip
import io.github.shuretokki.momiji.design.PlainField
import io.github.shuretokki.momiji.design.PlainIconButton
import io.github.shuretokki.momiji.design.SearchField
import io.github.shuretokki.momiji.design.Segment
import io.github.shuretokki.momiji.design.SettingsGear
import io.github.shuretokki.momiji.design.SliderScale
import io.github.shuretokki.momiji.design.Track
import io.github.shuretokki.momiji.design.ValueSlider
import io.github.shuretokki.momiji.design.WordTabs
import io.github.shuretokki.momiji.library.KindChoice
import io.github.shuretokki.momiji.library.KindFilter
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.shared.Dimens

internal val controlSamples = listOf(
    Sample(
        "MomijiButton",
        "Accent for one main action, Quiet for others. Light " +
            "sits on a green card, Danger is for what cannot come " +
            "back, Plain sits beside another button."
    ) { Buttons() },
    Sample("BusyButton", "Show work in progress inside its button.") {
        BusyButton("Save shelf", busy = true, onClick = {})
    },
    Sample(
        "MomijiIconButton and PlainIconButton",
        "MomijiIconButton sits alone in a page bar. PlainIconButton " +
            "sits inside a row or card that already has an edge."
    ) {
        var read by remember { mutableStateOf(false) }
        val id = if (read) {
            drawable.solar_check
        } else {
            drawable.solar_notebook_minimalistic
        }
        Row(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            MomijiIconButton(id, "Read", { read = !read })
            MomijiIconButton(id, "Read", null)
            PlainIconButton(id, "Read", { read = !read })
            PlainIconButton(id, "Read", null)
        }
    },
    Sample("CountBadge", "A number on a button. Nothing for zero.") {
        CountBadge(3)
        CountBadge(12)
    },
    Sample(
        "LinkRow",
        "Opens a page. Use ActionRow for something that happens here."
    ) {
        LinkRow(
            drawable.solar_notebook_bookmark,
            "New chapters",
            "2 titles"
        ) {}
    },
    Sample("IconCapsule", "Two separate actions share one edge.") {
        IconCapsule {
            PlainIconButton(drawable.solar_bell, "News", {})
            PlainIconButton(drawable.solar_magnifier, "Search", {})
        }
    },
    Sample("SettingsGear", "Open Settings from a tab's top strip.") {
        Row(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            SettingsGear({})
            IconCapsule {
                PlainIconButton(drawable.solar_bell, "News", {})
                SettingsGear({}, inCapsule = true)
            }
        }
    },
    Sample(
        "WordTabs",
        "Two to four views of one page, such as Popular and Latest."
    ) {
        var tab by remember { mutableIntStateOf(0) }
        WordTabs(
            arrayOf("Titles", "Authors"),
            tab,
            onSelect = { tab = it }
        )
    },
    Sample("PageChip", "One page of a long chapter list.") {
        var page by remember { mutableIntStateOf(1) }
        Row(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            PageChip("1", page == 1, onClick = { page = 1 })
            PageChip("2", page == 2, onClick = { page = 2 })
        }
    },
    Sample("KindFilter", "Show when your library has both formats.") {
        var picked by remember { mutableStateOf<TitleKind?>(null) }
        KindFilter(KindChoice(picked) { picked = it })
    },
    Sample(
        "Track and Segment",
        "Two or three short choices inside a setting row. Use " +
            "MenuSetting for more."
    ) {
        var wide by remember { mutableStateOf(false) }
        Track(Modifier.selectableGroup()) {
            Segment("Narrow", !wide) { wide = false }
            Segment("Wide", wide) { wide = true }
        }
    },
    Sample(
        "ValueSlider",
        "A range where exact numbers matter little. Use StepSetting " +
            "when they do."
    ) {
        var value by remember { mutableFloatStateOf(1f) }
        val scale = SliderScale(0f..2f, Float::toInt)
        ValueSlider(value, "Spacing", { value = it }, scale)
        ValueSlider(value, "Spacing", null, scale)
    },
    Sample(
        "SearchField",
        "Search or filter a list. It has a clear button."
    ) {
        SearchField(
            rememberTextFieldState(),
            stringResource(string.search_novels)
        )
    },
    Sample(
        "EntryField",
        "Type one value into a form, such as a shelf name."
    ) {
        EntryField(rememberTextFieldState("Paper Lanterns"), "Shelf")
        EntryField(
            rememberTextFieldState("Paper Lanterns"),
            "Shelf",
            state = FieldState(enabled = false)
        )
        EntryField(
            rememberTextFieldState(),
            "Shelf",
            state = FieldState(error = "Enter a shelf name.")
        )
    },
    Sample("PlainField", "Type one value into a row without a card.") {
        PlainField(rememberTextFieldState(), "List address")
    }
)

@Composable
private fun Buttons() {
    var saved by remember { mutableStateOf(false) }
    val gap = Arrangement.spacedBy(Dimens.spaceSm)
    Column(Modifier, gap) {
        FlowRow(Modifier, gap) {
            for (look in ButtonLook.entries) {
                MomijiButton(look.name, {}, look = look)
            }
        }
        FlowRow(Modifier, gap) {
            for (size in ButtonSize.entries) {
                MomijiButton(size.name, {}, size = size)
            }
            MomijiButton(onClick = null) { Text("Waiting") }
        }
        MomijiButton(onClick = { saved = !saved }) {
            Icon(painterResource(drawable.solar_bookmark), null)
            Text(if (saved) "Saved" else "Save")
        }
    }
}
