package io.github.shuretokki.sonnet.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.LoadingBar
import io.github.shuretokki.sonnet.design.PageSize
import io.github.shuretokki.sonnet.design.ProgressRing
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun HomeRefresh(
    busy: Boolean,
    refresh: () -> Unit,
    content: @Composable () -> Unit
) {
    val call by rememberUpdatedState(refresh)
    val limit = with(LocalDensity.current) { PageSize.shelf.toPx() }
    val pull = remember(limit, busy) {
        HomePull(limit, busy) { call() }
    }
    val label = stringResource(R.string.refresh_home)
    Box(
        Modifier.nestedScroll(pull).semantics {
            if (!busy) {
                customActions = listOf(
                    CustomAccessibilityAction(label) {
                        refresh()
                        true
                    }
                )
            }
        },
        contentAlignment = Alignment.TopCenter
    ) {
        content()
        if (busy) {
            LoadingBar()
        } else if (pull.share > 0f) {
            ProgressRing(
                { pull.share },
                Modifier.padding(Dimens.spaceSm)
            )
        }
    }
}

private class HomePull(
    private val limit: Float,
    private val busy: Boolean,
    private val refresh: () -> Unit
) : NestedScrollConnection {
    private var pulled by mutableFloatStateOf(0f)
    val share get() = (pulled / limit).coerceIn(0f, 1f)

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        val back = available.y.coerceIn(-pulled, 0f)
        pulled += back
        return Offset(0f, back)
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        if (busy || source != NestedScrollSource.UserInput) {
            return Offset.Zero
        }
        val down = available.y.coerceAtLeast(0f)
        pulled += down
        return Offset(0f, down)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val full = share == 1f
        pulled = 0f
        if (full) refresh()
        return Velocity.Zero
    }
}
