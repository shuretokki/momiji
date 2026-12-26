package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.outlined
import io.github.shuretokki.sonnet.shared.Dimens
import kotlinx.coroutines.delay

private const val HINT_MS = 4000L

/** Say once how reading controls come back. */
@Composable
internal fun ControlsHint(onSeen: () -> Unit) {
    val seen by rememberUpdatedState(onSeen)
    LaunchedEffect(Unit) {
        delay(HINT_MS)
        seen()
    }
    val c = SonnetTheme.colors
    val shape = SonnetTheme.shapes.small
    Text(
        stringResource(R.string.controls_hint),
        Modifier.navigationBarsPadding().padding(Dimens.spaceMd)
            .background(c.raised, shape).outlined(shape)
            .padding(Dimens.spaceMd, 10.dp),
        color = c.text,
        style = SonnetTheme.text.note
    )
}
