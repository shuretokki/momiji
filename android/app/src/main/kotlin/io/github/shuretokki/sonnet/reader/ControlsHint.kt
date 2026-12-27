package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.surface
import io.github.shuretokki.sonnet.shared.Dimens
import kotlinx.coroutines.delay

private const val HINT_MS = 4000L

/**
 * Explain how to bring back hidden reader controls.
 *
 * @param onTimeout Action after this hint has stayed visible for
 *     [HINT_MS] milliseconds.
 */
@Composable
internal fun ControlsHint(onTimeout: () -> Unit) {
    val done by rememberUpdatedState(onTimeout)
    LaunchedEffect(Unit) {
        delay(HINT_MS)
        done()
    }
    val c = SonnetTheme.colors
    val shape = SonnetTheme.shapes.small
    Text(
        stringResource(R.string.controls_hint),
        Modifier.navigationBarsPadding().padding(Dimens.spaceMd)
            .surface(shape, c.raised)
            .padding(Dimens.spaceMd, Dimens.spaceSm),
        color = c.text,
        style = SonnetTheme.text.note
    )
}
