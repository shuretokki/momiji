package io.github.shuretokki.sonnet.browse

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.LineSize
import io.github.shuretokki.sonnet.design.PlainIconButton
import io.github.shuretokki.sonnet.design.PluginSize
import io.github.shuretokki.sonnet.design.RowSize
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.cardRow
import io.github.shuretokki.sonnet.shared.Dimens
import kotlinx.coroutines.launch

@Composable
internal fun PluginListsSheet(
    state: PluginsState,
    actions: PluginActions,
    close: () -> Unit
) = PluginSheet(close) {
    ListsHeading(close)
    Column {
        for ((i, list) in state.lists.withIndex()) {
            SavedList(
                list,
                !state.status.busy,
                Modifier.cardRow(first = i == 0, last = false)
            ) { actions.removeList(list.url) }
        }
        state.status.adding?.let {
            AddingList(
                it,
                Modifier.cardRow(state.lists.isEmpty(), false)
            )
        }
        NewList(
            state,
            Modifier.cardRow(
                state.lists.isEmpty() && state.status.adding == null,
                last = true
            ),
            actions::addList
        )
    }
    PluginFileRow(onFile = actions::addFile)
    NoticeLine(state.status.notice)
    Text(
        stringResource(R.string.plugins_address_note),
        color = SonnetTheme.colors.textSoft,
        style = SonnetTheme.text.note
    )
}

@Composable
private fun ListsHeading(close: () -> Unit) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.plugins_lists),
            Modifier.weight(1f).semantics { heading() },
            SonnetTheme.colors.text,
            style = SonnetTheme.text.heading
        )
        SonnetButton(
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
    modifier: Modifier = Modifier,
    onRemove: () -> Unit
) = ListRow(R.drawable.ph_list_bullets, modifier) {
    val count = list.count?.let {
        pluralStringResource(R.plurals.plugins, it, it)
    }
    ListText(
        list.name,
        listOfNotNull(count, list.owner).joinToString(" · "),
        Modifier.weight(1f)
    )
    PlainIconButton(
        R.drawable.ph_trash,
        stringResource(R.string.remove_list, list.name),
        onRemove,
        SonnetTheme.colors.textSoft,
        enabled
    )
}

@Composable
private fun AddingList(url: String, modifier: Modifier = Modifier) =
    ListRow(R.drawable.ph_list_bullets, modifier) {
        ListText(
            PluginList(url).name,
            stringResource(R.string.plugins_adding),
            Modifier.weight(1f)
        )
        CircularProgressIndicator(
            Modifier.padding(end = Dimens.spaceSm)
                .size(IconSize.medium),
            strokeWidth = LineSize.thick
        )
    }

@Composable
private fun NewList(
    state: PluginsState,
    modifier: Modifier = Modifier,
    onAdd: (String) -> Unit
) {
    val field = rememberTextFieldState()
    val url = field.text.toString().trim()
    val saved = state.lists.any { it.url == url }
    val add = {
        if (url.isNotEmpty() && !saved && !state.status.busy) onAdd(url)
    }
    LaunchedEffect(saved) { if (saved) field.clearText() }
    ListRow(R.drawable.ph_plus, modifier) {
        AddressField(field, Modifier.weight(1f), add)
        if (url.isEmpty()) {
            PasteButton(field)
        } else {
            SonnetButton(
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
        R.drawable.ph_clipboard_text,
        stringResource(R.string.paste),
        paste,
        SonnetTheme.colors.action
    )
}

@Composable
private fun AddressField(
    field: TextFieldState,
    modifier: Modifier = Modifier,
    onDone: () -> Unit
) {
    val c = SonnetTheme.colors
    val style = SonnetTheme.text.body
    val label = stringResource(R.string.plugins_address)
    BasicTextField(
        field,
        modifier.semantics { contentDescription = label },
        textStyle = style.copy(color = c.text),
        cursorBrush = SolidColor(c.action),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Done
        ),
        onKeyboardAction = { hideKeyboard ->
            onDone()
            hideKeyboard()
        },
        decorator = { inner ->
            Box(
                Modifier.heightIn(min = RowSize.touch),
                Alignment.CenterStart
            ) {
                if (field.text.isEmpty()) {
                    Text(
                        label,
                        Modifier.clearAndSetSemantics { },
                        color = c.textSoft,
                        style = style
                    )
                }
                inner()
            }
        }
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
    val c = SonnetTheme.colors
    Box(
        Modifier.size(PluginSize.row).background(
            c.raised,
            SonnetTheme.shapes.small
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
        color = SonnetTheme.colors.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.name
    )
    Text(
        note,
        color = SonnetTheme.colors.textSoft,
        style = SonnetTheme.text.note
    )
}
