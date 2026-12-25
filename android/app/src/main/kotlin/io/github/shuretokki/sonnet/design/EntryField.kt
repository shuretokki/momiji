package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction

@Composable
fun EntryField(
    field: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {}
) = OutlinedTextField(
    field,
    modifier.fillMaxWidth(),
    label = { Text(label) },
    lineLimits = TextFieldLineLimits.SingleLine,
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
    onKeyboardAction = { onDone() },
    shape = SonnetTheme.shapes.small
)
