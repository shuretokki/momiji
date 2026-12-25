package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
fun SearchField(
    field: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {}
) = SingleLineTextField(
    field,
    label,
    FieldKeyboard(ImeAction.Search, onDone),
    modifier
) { inner ->
    val soft = SonnetTheme.colors.textSoft
    Icon(
        painterResource(R.drawable.ph_magnifying_glass),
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
                style = SonnetTheme.text.body
            )
        }
        inner()
    }
    if (field.text.isNotEmpty()) {
        IconButton(field::clearText, Modifier.size(48.dp)) {
            Icon(
                painterResource(R.drawable.ph_x),
                stringResource(R.string.clear_search),
                tint = soft
            )
        }
    }
}

internal class FieldKeyboard(
    val action: ImeAction,
    val onDone: () -> Unit
)

@Composable
internal fun SingleLineTextField(
    field: TextFieldState,
    label: String,
    keyboard: FieldKeyboard,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.(@Composable () -> Unit) -> Unit
) {
    val c = SonnetTheme.colors
    val shape = SonnetTheme.shapes.small
    BasicTextField(
        field,
        modifier.fillMaxWidth()
            .semantics { contentDescription = label },
        textStyle = SonnetTheme.text.body.copy(color = c.text),
        cursorBrush = SolidColor(c.action),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(imeAction = keyboard.action),
        onKeyboardAction = { performDefaultAction ->
            keyboard.onDone()
            performDefaultAction()
        },
        decorator = TextFieldDecorator { inner ->
            Row(
                Modifier.heightIn(min = 48.dp)
                    .background(c.card, shape).outlined(shape)
                    .padding(start = Dimens.spaceMd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                content(inner)
            }
        }
    )
}
