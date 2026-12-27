package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color

@OptIn(ExperimentalMaterial3Api::class)
private val opensFully = setOf(SheetValue.Hidden, SheetValue.Expanded)

/**
 * Show a sheet that rises from below.
 *
 * @param onClose Action to run after this sheet closes.
 * @param clear Whether a page behind stays bright, and a tall sheet
 *   opens halfway. Use this when its controls change that page.
 * @param closing Set to true to play this sheet's exit animation.
 * @param content Content inside this sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SonnetSheet(
    onClose: () -> Unit,
    clear: Boolean = false,
    closing: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheet = rememberBottomSheetState(
        SheetValue.Hidden,
        if (clear) SheetValue.entries.toSet() else opensFully
    )
    LaunchedEffect(sheet, closing) {
        if (!closing) return@LaunchedEffect
        sheet.hide()
        onClose()
    }
    ModalBottomSheet(
        onClose,
        sheetState = sheet,
        scrimColor = if (clear) {
            Color.Transparent
        } else {
            BottomSheetDefaults.ScrimColor
        }
    ) {
        content()
        NoticeAboveSheet(onClose)
    }
}
