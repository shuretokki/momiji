package io.github.shuretokki.momiji.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show a search field with a hint when empty and a clear button when
 * filled.
 *
 * @param field Editable query, cursor, and selection.
 * @param label Hint text and accessible name of this field.
 * @param modifier Layout for this field.
 * @param onDone Action for a keyboard search after focus clears.
 */
@Composable
fun SearchField(
    field: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {}
) {
    val focus = LocalFocusManager.current
    SingleLineTextField(
        field,
        FieldKeyboard(ImeAction.Search) {
            focus.clearFocus()
            onDone()
        },
        searchDecorator(field, label),
        modifier.semantics { contentDescription = label }
    )
}

private fun searchDecorator(field: TextFieldState, label: String) =
    fieldDecorator { inner ->
        val soft = MomijiTheme.colors.textSoft
        Icon(
            painterResource(R.drawable.solar_magnifier),
            null,
            Modifier.padding(end = Dimens.spaceSm),
            tint = soft
        )
        Box(Modifier.weight(1f)) {
            if (field.text.isEmpty()) {
                Text(
                    label,
                    Modifier.clearAndSetSemantics { },
                    color = soft,
                    maxLines = 1,
                    style = MomijiTheme.text.body
                )
            }
            inner()
        }
        if (field.text.isNotEmpty()) {
            PlainIconButton(
                R.drawable.solar_close,
                stringResource(R.string.clear_search),
                field::clearText,
                soft
            )
        }
    }

@Immutable
class FieldKeyboard(
    val action: ImeAction = ImeAction.Done,
    val type: KeyboardType = KeyboardType.Text,
    val onDone: () -> Unit = {}
)

/**
 * Draw a themed text field that keeps entry on one line.
 *
 * Password fields hide their text and disable autocorrect.
 * A keyboard action runs your callback before its default behavior.
 *
 * @param field Editable text, cursor, and selection.
 * @param keyboard Input type, keyboard action, and callback.
 * @param decorator Draws surrounding content and places editable text.
 * @param modifier Layout and semantics for this full-width field.
 * @param enabled Whether this field accepts input.
 */
@Composable
internal fun SingleLineTextField(
    field: TextFieldState,
    keyboard: FieldKeyboard,
    decorator: TextFieldDecorator,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val c = MomijiTheme.colors
    val mod = modifier.fillMaxWidth()
    val text = MomijiTheme.text.body.copy(color = c.text)
    val cursor = SolidColor(c.action)
    val opts = KeyboardOptions(
        keyboardType = keyboard.type,
        imeAction = keyboard.action
    )
    val done = KeyboardActionHandler { next ->
        keyboard.onDone()
        next()
    }
    if (keyboard.type == KeyboardType.Password) {
        BasicSecureTextField(
            field,
            mod,
            enabled = enabled,
            textStyle = text,
            cursorBrush = cursor,
            textObfuscationMode = TextObfuscationMode.Hidden,
            keyboardOptions = opts.copy(autoCorrectEnabled = false),
            onKeyboardAction = done,
            decorator = decorator
        )
    } else {
        BasicTextField(
            field,
            mod,
            enabled = enabled,
            textStyle = text,
            cursorBrush = cursor,
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = opts,
            onKeyboardAction = done,
            decorator = decorator
        )
    }
}

/**
 * Wrap editable text and its controls in a shared field surface.
 *
 * @param error Whether to show an error-colored outline.
 * @param content Draws this field's row and places its editable text.
 * @return Decorator for a field with space for icons or other content.
 */
internal fun fieldDecorator(
    error: Boolean = false,
    content: @Composable RowScope.(@Composable () -> Unit) -> Unit
) = TextFieldDecorator { inner ->
    val shape = MomijiTheme.shapes.small
    val mod = Modifier.heightIn(min = RowSize.touch)
        .background(MomijiTheme.colors.card, shape)
    val edge = if (error) {
        mod.border(LineSize.thin, MomijiTheme.colors.error, shape)
    } else {
        mod.outlined(shape)
    }
    Row(
        edge.padding(start = Dimens.spaceMd),
        verticalAlignment = Alignment.CenterVertically
    ) { content(inner) }
}
