package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.ImeAction

@Composable
fun EntryField(
    field: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    password: Boolean = false,
    onDone: () -> Unit = {}
) = Column(modifier) {
    Text(
        label,
        Modifier.clearAndSetSemantics { },
        color = SonnetTheme.colors.textSoft,
        style = SonnetTheme.text.label
    )
    SingleLineTextField(
        field,
        label,
        FieldKeyboard(ImeAction.Done, onDone, password)
    ) { inner -> inner() }
}
