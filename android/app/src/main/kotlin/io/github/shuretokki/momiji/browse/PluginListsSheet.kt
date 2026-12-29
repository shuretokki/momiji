package io.github.shuretokki.momiji.browse

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.FieldKeyboard
import io.github.shuretokki.momiji.design.FoldRow
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PlainField
import io.github.shuretokki.momiji.design.PlainIconButton
import io.github.shuretokki.momiji.design.PluginSize
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.Spinner
import io.github.shuretokki.momiji.design.cardRow
import io.github.shuretokki.momiji.shared.Dimens
import kotlinx.coroutines.launch

/**
 * Manage saved plugin lists and offer installation from a file.
 *
 * @param state Saved lists and any add operation in progress.
 * @param actions Actions to add a list or file, or remove a list.
 * @param close Action that dismisses this sheet.
 */
@Composable
internal fun PluginListsSheet(
    state: PluginsState,
    actions: PluginActions,
    close: () -> Unit
) = PluginSheet(close) { end ->
    ListsHeading { end {} }
    Column {
        for ((i, list) in state.lists.withIndex()) {
            SavedList(
                list,
                !state.status.busy,
                onRemove = { actions.removeList(list.url) },
                modifier = Modifier.cardRow(i == 0, last = false)
            )
        }
        val url = state.status.adding
        NewList(
            state,
            actions::addList,
            Modifier.cardRow(
                first = state.lists.isEmpty(),
                last = url == null
            )
        )
        FoldRow(url) {
            AddingList(it, Modifier.cardRow(first = false, last = true))
        }
    }
    PluginFileRow(onFile = actions::addFile)
    NoticeLine(state.status.notice)
    Text(
        stringResource(R.string.plugins_address_note),
        color = MomijiTheme.colors.textSoft,
        style = MomijiTheme.text.note
    )
}

@Composable
private fun ListsHeading(close: () -> Unit) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.plugins_lists),
            Modifier.weight(1f).semantics { heading() },
            MomijiTheme.colors.text,
            style = MomijiTheme.text.heading
        )
        MomijiButton(
            stringResource(R.string.verify_done),
            close,
            look = ButtonLook.Quiet,
            size = ButtonSize.Compact
        )
    }

@Composable
private fun SavedList(
    list: PluginList,
    enabled: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) = ListRow(R.drawable.solar_list, modifier) {
    val count = list.count?.let {
        pluralStringResource(R.plurals.plugins, it, it)
    }
    ListText(
        list.name,
        listOfNotNull(count, list.owner).joinToString(" · "),
        Modifier.weight(1f)
    )
    PlainIconButton(
        R.drawable.solar_trash_bin_minimalistic,
        stringResource(R.string.remove_list, list.name),
        if (enabled) onRemove else null,
        MomijiTheme.colors.textSoft
    )
}

@Composable
private fun ListRow(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) = Row(
    modifier.fillMaxWidth().heightIn(min = RowSize.tall)
        .padding(Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceSm),
    Alignment.CenterVertically
) {
    val c = MomijiTheme.colors
    Box(
        Modifier.size(PluginSize.row).background(
            c.raised,
            MomijiTheme.shapes.small
        ),
        Alignment.Center
    ) {
        Icon(
            painterResource(icon),
            null,
            Modifier.size(IconSize.medium),
            c.text
        )
    }
    content()
}

@Composable
private fun ListText(
    name: String,
    note: String,
    modifier: Modifier = Modifier
) = Column(modifier) {
    Text(
        name,
        color = MomijiTheme.colors.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MomijiTheme.text.name
    )
    Text(
        note,
        color = MomijiTheme.colors.textSoft,
        style = MomijiTheme.text.note
    )
}

@Composable
private fun NewList(
    state: PluginsState,
    onAdd: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val field = rememberTextFieldState()
    val url = field.text.toString().trim()
    val saved = state.lists.any { it.url == url }
    val add = {
        if (url.isNotEmpty() && !saved && !state.status.busy) onAdd(url)
    }
    SideEffect(saved) { if (saved) field.clearText() }
    ListRow(R.drawable.solar_add, modifier) {
        PlainField(
            field,
            stringResource(R.string.plugins_address),
            Modifier.weight(1f),
            FieldKeyboard(type = KeyboardType.Uri, onDone = add)
        )
        if (url.isEmpty()) {
            PasteButton(field)
        } else {
            MomijiButton(
                add,
                look = ButtonLook.Quiet,
                size = ButtonSize.Compact
            ) {
                Text(stringResource(R.string.plugins_add))
            }
        }
    }
}

@Composable
private fun PasteButton(field: TextFieldState) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val paste: () -> Unit = {
        val _ = scope.launch {
            val clip = clipboard.getClipEntry()?.clipData
            val text = clip?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)?.text
            if (text != null) {
                field.setTextAndPlaceCursorAtEnd(text.trim().toString())
            }
        }
    }
    PlainIconButton(
        R.drawable.solar_clipboard_text,
        stringResource(R.string.paste),
        paste,
        MomijiTheme.colors.action
    )
}

@Composable
private fun AddingList(url: String, modifier: Modifier = Modifier) =
    ListRow(R.drawable.solar_list, modifier) {
        ListText(
            PluginList(url).name,
            stringResource(R.string.plugins_adding),
            Modifier.weight(1f)
        )
        Spinner(Modifier.padding(end = Dimens.spaceSm))
    }
