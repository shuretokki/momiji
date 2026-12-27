package io.github.shuretokki.sonnet.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * Flip a directional icon horizontally in right-to-left layouts.
 *
 * @return Modifier with a horizontal flip in right-to-left layouts,
 *     or its receiver in left-to-right layouts.
 */
@Composable
@ReadOnlyComposable
internal fun Modifier.mirrorInRtl(): Modifier =
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        scale(-1f, 1f)
    } else {
        this
    }
