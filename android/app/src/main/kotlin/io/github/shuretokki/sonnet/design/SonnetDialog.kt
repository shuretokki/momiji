package io.github.shuretokki.sonnet.design

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Present a question with two answers in a scrollable modal dialog.
 *
 * @param choices Button labels and whether to highlight danger.
 * @param onAnswer Receives true for acceptance or false for refusal.
 * @param modifier Layout for this dialog's card.
 * @param onDismiss Handles Back or an outside press separately.
 * @param content Question and supporting content above both answers.
 */
@Composable
internal fun SonnetDialog(
    choices: DialogChoices,
    onAnswer: (accepted: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) = Dialog(onDismiss) {
    Column(
        modifier
            .surface(SonnetTheme.shapes.large, SonnetTheme.colors.card)
            .verticalScroll(rememberScrollState())
            .padding(Dimens.spaceLg),
        Arrangement.spacedBy(Dimens.spaceSm),
        Alignment.CenterHorizontally
    ) {
        content()
        Answers(choices, onAnswer)
    }
}

internal class DialogChoices(
    @get:StringRes val no: Int,
    @get:StringRes val yes: Int,
    val destructive: Boolean = false
)

internal val DIALOG_ICON_SIZE = 52.dp

/**
 * Center a question heading and its explanation inside a dialog.
 *
 * @param title Question or heading that screen readers can navigate to.
 * @param note Explanation below this heading.
 * @param modifier Layout for this heading and note.
 */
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
) = Column(
    Modifier.padding(top = Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceSm)
) {
    SonnetButton(
        stringResource(choices.yes),
        { onAnswer(true) },
        Modifier.fillMaxWidth(),
        if (choices.destructive) {
            ButtonLook.Danger
        } else {
            ButtonLook.Accent
        }
    )
    SonnetButton(
        stringResource(choices.no),
        { onAnswer(false) },
        Modifier.fillMaxWidth(),
        ButtonLook.Quiet
    )
}
