package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

@Composable
fun EntryField(
    field: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    keyboard: FieldKeyboard = FieldKeyboard(),
    state: FieldState = FieldState()
) = Column(modifier.dimUnless(state.enabled)) {
    Text(
        label,
        Modifier.clearAndSetSemantics { },
        color = SonnetTheme.colors.textSoft,
        style = SonnetTheme.text.label
    )
    val msg = state.error
    val mod = Modifier.semantics {
        contentDescription = label
        if (msg != null) error(msg)
    }
    SingleLineTextField(
        field,
        keyboard,
        fieldDecorator(error = msg != null) { inner -> inner() },
        mod,
        enabled = state.enabled
    )
    if (msg != null) {
        Text(
            msg,
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = SonnetTheme.colors.error,
            style = SonnetTheme.text.note
        )
    }
}

@Immutable
data class FieldState(
    val error: String? = null,
    val enabled: Boolean = true
)

@Composable
internal fun PlainField(
    field: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    keyboard: FieldKeyboard = FieldKeyboard()
) = SingleLineTextField(
    field,
    keyboard,
    TextFieldDecorator { inner ->
        Box(
            Modifier.heightIn(min = RowSize.touch),
            Alignment.CenterStart
        ) {
            if (field.text.isEmpty()) FieldHint(label)
            inner()
        }
    },
    modifier.semantics { contentDescription = label }
)

@Composable
private fun FieldHint(label: String) = Text(
    label,
    Modifier.clearAndSetSemantics { },
    color = SonnetTheme.colors.textSoft,
    style = SonnetTheme.text.body
)
