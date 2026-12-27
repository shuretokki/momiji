package io.github.shuretokki.sonnet.gallery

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
import io.github.shuretokki.sonnet.R.drawable
import io.github.shuretokki.sonnet.design.BusyButton
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.CountBadge
import io.github.shuretokki.sonnet.design.EntryField
import io.github.shuretokki.sonnet.design.FieldState
import io.github.shuretokki.sonnet.design.IconCapsule
import io.github.shuretokki.sonnet.design.LinkRow
import io.github.shuretokki.sonnet.design.PageChip
import io.github.shuretokki.sonnet.design.PlainField
import io.github.shuretokki.sonnet.design.PlainIconButton
import io.github.shuretokki.sonnet.design.SearchField
import io.github.shuretokki.sonnet.design.Segment
import io.github.shuretokki.sonnet.design.SettingsGear
import io.github.shuretokki.sonnet.design.SliderScale
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.Track
import io.github.shuretokki.sonnet.design.ValueSlider
import io.github.shuretokki.sonnet.design.WordTabs
import io.github.shuretokki.sonnet.shared.Dimens

internal val controlSamples = listOf(
    Sample(
        "SonnetButton",
        "Accent for one main action, Quiet for others. Light " +
            "sits on a green card, Danger is for what cannot come " +
            "back, Plain sits beside another button."
    ) { Buttons() },
    Sample("BusyButton", "Show work in progress inside its button.") {
        BusyButton("Save shelf", busy = true, onClick = {})
    },
    Sample(
        "SonnetIconButton and PlainIconButton",
        "SonnetIconButton sits alone in a page bar. PlainIconButton " +
            "sits inside a row or card that already has an edge."
    ) {
        var read by remember { mutableStateOf(false) }
        val id = if (read) drawable.ph_check else drawable.ph_book_open
        Row(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            SonnetIconButton(id, "Read", { read = !read })
            SonnetIconButton(id, "Read", null)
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
        LinkRow(drawable.ph_books, "New chapters", "2 novels") {}
    },
    Sample("IconCapsule", "Two separate actions share one edge.") {
        IconCapsule {
            PlainIconButton(drawable.ph_bell, "News", {})
            PlainIconButton(drawable.ph_magnifying_glass, "Search", {})
        }
    },
    Sample("SettingsGear", "Open Settings from a tab's top strip.") {
        Row(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            SettingsGear({})
            IconCapsule {
                PlainIconButton(drawable.ph_bell, "News", {})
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
            arrayOf("Novels", "Authors"),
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
        SearchField(rememberTextFieldState(), "Find a novel")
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
                SonnetButton(look.name, {}, look = look)
            }
        }
        FlowRow(Modifier, gap) {
            for (size in ButtonSize.entries) {
                SonnetButton(size.name, {}, size = size)
            }
            SonnetButton(onClick = null) { Text("Waiting") }
        }
        SonnetButton(onClick = { saved = !saved }) {
            Icon(painterResource(drawable.ph_bookmark_simple), null)
            Text(if (saved) "Saved" else "Save")
        }
    }
}
