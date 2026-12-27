package io.github.shuretokki.sonnet.design

import androidx.compose.animation.core.animate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val PULL_RESISTANCE = 0.5f

internal class PullRefresh(
    private val pullLimit: Float,
    private val scope: CoroutineScope,
    private val enabled: () -> Boolean,
    private val onThreshold: () -> Unit,
    private val onRefresh: () -> Unit
) : NestedScrollConnection {
    private var drag by mutableFloatStateOf(0f)
    private var rest by mutableFloatStateOf(0f)
    private var settle: Job? = null
    private var ticked = false
    private val travel get() = drag * PULL_RESISTANCE
    val offset get() = travel + rest
    val share get() = travel / pullLimit

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        val back = available.y.coerceIn(-drag, 0f)
        drag += back
        return Offset(0f, back)
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        if (!enabled() || available.y <= 0f ||
            source != NestedScrollSource.UserInput
        ) {
            return Offset.Zero
        }
        settle?.cancel()
        drag = (offset / PULL_RESISTANCE + available.y)
            .coerceAtMost(pullLimit / PULL_RESISTANCE)
        rest = 0f
        if (!ticked && share >= 1f) {
            ticked = true
            onThreshold()
        }
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val full = share >= 1f
        val moved = drag > 0f
        if (moved) {
            rest = travel
            drag = 0f
            settle = scope.launch {
                animate(rest, 0f, animationSpec = menuSpring) { v, _ ->
                    rest = v
                }
            }
        }
        ticked = false
        if (full && enabled()) onRefresh()
        val y = if (moved) available.y.coerceAtLeast(0f) else 0f
        return Velocity(0f, y)
    }
}
