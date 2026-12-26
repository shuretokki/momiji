package io.github.shuretokki.sonnet.design

import androidx.annotation.StringRes
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import io.github.shuretokki.sonnet.R
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Short message above a navigation bar.
 *
 * @property undo Action that takes a change back, or null.
 */
internal class Notice(
    @StringRes val text: Int,
    val undo: (suspend () -> Unit)? = null
)

/** Messages from any page. A new one replaces an older one. */
internal class Notices {
    private val queue = Channel<Notice>(Channel.CONFLATED)
    val all = queue.receiveAsFlow()

    fun show(notice: Notice) {
        val _ = queue.trySend(notice)
    }
}

@Composable
internal fun NoticeHost(notices: Notices) {
    val bar = remember { SnackbarHostState() }
    val texts = LocalResources.current
    // a page change must not stop an undo that already began.
    val scope = rememberCoroutineScope()
    LaunchedEffect(notices, texts) {
        notices.all.collectLatest { notice ->
            val res = bar.showSnackbar(
                texts.getString(notice.text),
                notice.undo?.let { texts.getString(R.string.undo) },
                duration = if (notice.undo == null) {
                    SnackbarDuration.Short
                } else {
                    SnackbarDuration.Long
                }
            )
            if (res == SnackbarResult.ActionPerformed) {
                val _ = scope.launch { notice.undo?.invoke() }
            }
        }
    }
    val c = SonnetTheme.colors
    SnackbarHost(bar) {
        Snackbar(
            it,
            shape = SonnetTheme.shapes.medium,
            containerColor = c.raised,
            contentColor = c.text,
            actionColor = c.action
        )
    }
}
