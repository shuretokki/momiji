package io.github.shuretokki.momiji.design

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
 * @param onClose Removes this sheet on dismissal. After a content
 *     action, this runs even if its hide animation stops early.
 * @param clear Whether to keep a page behind bright and allow a
 *     partially open sheet. Use this for controls that affect a page.
 * @param content Draws this sheet and receives a callback that runs
 *     an action once before dismissal starts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MomijiSheet(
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
