package io.github.shuretokki.momiji.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ActionRow
import io.github.shuretokki.momiji.design.AnchoredMenu
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.DialogChoices
import io.github.shuretokki.momiji.design.DialogText
import io.github.shuretokki.momiji.design.LinkSetting
import io.github.shuretokki.momiji.design.MenuRow
import io.github.shuretokki.momiji.design.MenuRows
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiDialog
import io.github.shuretokki.momiji.design.MomijiSheet
import io.github.shuretokki.momiji.design.PersistentSheet
import io.github.shuretokki.momiji.design.shapeHeight
import io.github.shuretokki.momiji.shared.Dimens

private val SHEET_ROOM = 320.dp

internal val overlaySamples = listOf(
    Sample(
        "MomijiSheet",
        "Details or actions for one item. A clear sheet keeps " +
            "its page bright, for controls that change that page."
    ) {
        FlowRow(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            SheetButton("Sheet", clear = false)
            SheetButton("Clear sheet", clear = true)
        }
    },
    Sample(
        "PersistentSheet",
        "Settings that change a page while you look at it. Drag its " +
            "handle or group names to resize. Tap a name to jump."
    ) { ReaderSheetSample() },
    Sample(
        "MomijiDialog",
        "One question that needs an answer. If an action can be " +
            "undone, do it and show a message with Undo instead."
    ) {
        FlowRow(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            DialogButton("Question", destructive = false)
            DialogButton("Cannot undo", destructive = true)
        }
    },
    Sample(
        "AnchoredMenu and MenuRow",
        "Show a name above choices and a check beside your pick. " +
            "Use MenuRows to put dividers between choices or actions."
    ) {
        FlowRow(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            SortMenu()
            ActionsMenu()
        }
    }
)

@Composable
private fun ReaderSheetSample() {
    val rows = arrayOf(
        arrayOf("Font", "Text size", "Alignment"),
        arrayOf("Line spacing", "Letter spacing", "Margins"),
        arrayOf("Background", "Layout", "Next chapter"),
        arrayOf("Full screen", "Keep screen on")
    )
    Box(Modifier.shapeHeight(SHEET_ROOM), Alignment.BottomCenter) {
        PersistentSheet(
            "Reader",
            arrayOf("Text", "Spacing", "Page", "Screen"),
            Dimens.spaceMd
        ) { idx ->
            for (label in rows[idx]) LinkSetting(label, {})
        }
    }
}

@Composable
private fun SheetButton(label: String, clear: Boolean) {
    var shown by remember { mutableStateOf(false) }
    MomijiButton(label, { shown = true }, look = ButtonLook.Quiet)
    if (!shown) return
    MomijiSheet({ shown = false }, clear) { end ->
        ActionRow(
            R.drawable.solar_check,
            "Mark as read",
            { end {} }
        )
        ActionRow(R.drawable.solar_close, "Remove", { end {} })
    }
}

@Composable
private fun DialogButton(label: String, destructive: Boolean) {
    var shown by remember { mutableStateOf(false) }
    MomijiButton(label, { shown = true }, look = ButtonLook.Quiet)
    if (!shown) return
    MomijiDialog(
        DialogChoices(
            R.string.plugins_cancel,
            R.string.clear,
            destructive
        ),
        { shown = false },
        onDismiss = { shown = false }
    ) {
        DialogText("Clear history?", "Reading places will be gone.")
    }
}

@Composable
private fun SortMenu() {
    val orders = listOf("Last read", "Title", "Author", "Date added")
    var order by remember { mutableStateOf(orders.first()) }
    AnchoredMenu({ open ->
        MomijiButton(order, open, look = ButtonLook.Quiet)
    }, title = "Sort by") { close ->
        MenuRows(orders) { name ->
            MenuRow(
                name,
                onClick = {
                    order = name
                    close()
                },
                selected = name == order
            )
        }
    }
}

@Composable
private fun ActionsMenu() = AnchoredMenu({ open ->
    MomijiButton("Chapter actions", open, look = ButtonLook.Quiet)
}) { close ->
    MenuRows(listOf("First chapter", "Last chapter")) { name ->
        MenuRow(name, close)
    }
}
