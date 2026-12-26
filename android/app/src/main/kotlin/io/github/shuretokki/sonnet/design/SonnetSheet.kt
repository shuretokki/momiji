package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@OptIn(ExperimentalMaterial3Api::class)
private val opensFully = setOf(SheetValue.Hidden, SheetValue.Expanded)

/**
 * Show a sheet that rises from below.
 *
 * @param onClose Action after a person swipes or taps it away.
 * @param clear Whether a page behind stays bright, and a tall sheet
 *   opens halfway. Use this when its controls change that page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SonnetSheet(
    onClose: () -> Unit,
    clear: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) = ModalBottomSheet(
    onClose,
    sheetState = rememberBottomSheetState(
        SheetValue.Hidden,
        if (clear) SheetValue.entries.toSet() else opensFully
    ),
    scrimColor = if (clear) {
        Color.Transparent
    } else {
        BottomSheetDefaults.ScrimColor
    }
) {
    content()
    NoticeAboveSheet(onClose)
}
