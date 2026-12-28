package io.github.shuretokki.momiji.reader

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.surface
import io.github.shuretokki.momiji.shared.Dimens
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
    val c = MomijiTheme.colors
    val shape = MomijiTheme.shapes.small
    Text(
        stringResource(R.string.controls_hint),
        Modifier.navigationBarsPadding().padding(Dimens.spaceMd)
            .surface(shape, c.raised)
            .padding(Dimens.spaceMd, Dimens.spaceSm),
        color = c.text,
        style = MomijiTheme.text.note
    )
}
