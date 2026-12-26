package io.github.shuretokki.sonnet.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ActionRow
import io.github.shuretokki.sonnet.design.AnchoredMenu
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.DialogChoices
import io.github.shuretokki.sonnet.design.DialogText
import io.github.shuretokki.sonnet.design.MenuRow
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetDialog
import io.github.shuretokki.sonnet.design.SonnetSheet
import io.github.shuretokki.sonnet.shared.Dimens

internal val overlaySamples = listOf(
    Sample(
        "SonnetSheet",
        "Details or actions for one item. A clear sheet keeps " +
            "its page bright, for controls that change that page."
    ) {
        FlowRow(Modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
            SheetButton("Sheet", clear = false)
            SheetButton("Clear sheet", clear = true)
        }
    },
    Sample(
        "SonnetDialog",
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
        "Four or more choices beside their button. Use Track for two " +
            "or three short ones."
    ) { SortMenu() }
)

@Composable
private fun SheetButton(label: String, clear: Boolean) {
    var shown by remember { mutableStateOf(false) }
    SonnetButton(label, { shown = true }, look = ButtonLook.Quiet)
    if (!shown) return
    SonnetSheet({ shown = false }, clear) {
        ActionRow(
            R.drawable.ph_check,
            "Mark as read",
            { shown = false }
        )
        ActionRow(R.drawable.ph_x, "Remove", { shown = false })
    }
}

@Composable
private fun DialogButton(label: String, destructive: Boolean) {
    var shown by remember { mutableStateOf(false) }
    SonnetButton(label, { shown = true }, look = ButtonLook.Quiet)
    if (!shown) return
    SonnetDialog(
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
        SonnetButton(order, open, look = ButtonLook.Quiet)
    }) { close ->
        for (name in orders) {
            MenuRow(name, selected = name == order, onClick = {
                order = name
                close()
            })
        }
    }
}
