package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color

/**
 * Show a sheet that rises from below.
 *
 * @param onClose This callback removes this sheet after dismissal or
 *   if dismissal stops early.
 * @param clear Whether a page behind stays bright, and a tall sheet
 *   opens halfway. Use this when its controls change that page.
 * @param content Sheet content. Its callback runs an action once before
 *   dismissal starts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SonnetSheet(
    onClose: () -> Unit,
    clear: Boolean = false,
    content: @Composable ColumnScope.(FinishSheet) -> Unit
) {
    val closing = remember { mutableStateOf(false) }
    val close = rememberUpdatedState(onClose)
    val sheet = rememberBottomSheetState(
        SheetValue.Hidden,
        if (clear) SheetValue.entries.toSet() else opensFully
    )
    val end: FinishSheet = { work ->
        if (!closing.value) {
            closing.value = true
            work()
        }
    }
    LaunchedEffect(sheet, closing.value) {
        if (!closing.value) return@LaunchedEffect
        try {
            sheet.hide()
        } finally {
            close.value()
        }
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
        content(end)
        NoticeAboveSheet { end {} }
    }
}

internal typealias FinishSheet = (() -> Unit) -> Unit

@OptIn(ExperimentalMaterial3Api::class)
private val opensFully = setOf(SheetValue.Hidden, SheetValue.Expanded)
