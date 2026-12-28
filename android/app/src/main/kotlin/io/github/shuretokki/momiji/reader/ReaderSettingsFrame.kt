package io.github.shuretokki.momiji.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.shuretokki.momiji.design.PersistentSheet
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.sheetPeekHeight
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Place a settings sheet over a sample with room for navigation.
 *
 * @param title Title shown on this sheet.
 * @param tabs Names of settings groups in display order.
 * @param sample Draws a preview with space for navigation and this sheet.
 * @param content Draws controls for a zero-based group index.
 */
@Composable
internal fun ReaderSettingsFrame(
    title: String,
    tabs: Array<String>,
    sample: @Composable (PaddingValues) -> Unit,
    content: @Composable (Int) -> Unit
) = Box(Modifier.fillMaxSize()) {
    val safe = WindowInsets.safeDrawing
    val pad = safe.asPaddingValues()
    val top = RowSize.touch + Dimens.spaceSm * 2 +
        pad.calculateTopPadding()
    val inset = sheetPeekHeight + pad.calculateBottomPadding()
    sample(PaddingValues(top = top, bottom = inset))
    val side = safe.only(WindowInsetsSides.Horizontal)
    PersistentSheet(
        title,
        tabs,
        top,
        Modifier.align(Alignment.BottomCenter)
            .windowInsetsPadding(side),
        content = content
    )
}
