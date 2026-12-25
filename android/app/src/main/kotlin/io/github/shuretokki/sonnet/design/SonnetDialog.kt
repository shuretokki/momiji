package io.github.shuretokki.sonnet.design

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.github.shuretokki.sonnet.shared.Dimens

internal val DIALOG_ICON_SIZE = 52.dp

internal class DialogChoices(
    @get:StringRes val no: Int,
    @get:StringRes val yes: Int,
    val destructive: Boolean = false
)

@Composable
internal fun SonnetDialog(
    choices: DialogChoices,
    onAnswer: (accepted: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) = Dialog(onDismiss) {
    val shape = SonnetTheme.shapes.large
    Column(
        modifier.clip(shape).background(SonnetTheme.colors.card)
            .outlined(shape)
            .verticalScroll(rememberScrollState())
            .padding(Dimens.spaceLg),
        Arrangement.spacedBy(Dimens.spaceSm),
        Alignment.CenterHorizontally
    ) {
        content()
        Answers(choices, onAnswer)
    }
}

@Composable
internal fun DialogText(
    title: String,
    note: String,
    modifier: Modifier = Modifier
) = Column(
    modifier.padding(top = Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceSm),
    Alignment.CenterHorizontally
) {
    Text(
        title,
        Modifier.semantics { heading() },
        SonnetTheme.colors.text,
        textAlign = TextAlign.Center,
        style = SonnetTheme.text.heading
    )
    Text(
        note,
        color = SonnetTheme.colors.textSoft,
        textAlign = TextAlign.Center,
        style = SonnetTheme.text.note
    )
}

@Composable
private fun Answers(
    choices: DialogChoices,
    onAnswer: (accepted: Boolean) -> Unit
) = Row(
    Modifier.padding(top = Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceSm)
) {
    val c = SonnetTheme.colors
    Button(
        { onAnswer(false) },
        Modifier.weight(1f),
        colors = ButtonDefaults.buttonColors(c.raised, c.text)
    ) { Text(stringResource(choices.no)) }
    val scheme = MaterialTheme.colorScheme
    val colors = if (choices.destructive) {
        ButtonDefaults.buttonColors(scheme.error, scheme.onError)
    } else {
        ButtonDefaults.buttonColors()
    }
    Button(
        { onAnswer(true) },
        Modifier.weight(1f),
        colors = colors
    ) { Text(stringResource(choices.yes)) }
}
