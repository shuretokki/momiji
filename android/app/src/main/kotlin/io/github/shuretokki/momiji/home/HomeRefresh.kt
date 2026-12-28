package io.github.shuretokki.momiji.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.PillMark
import io.github.shuretokki.momiji.design.PillStatus
import io.github.shuretokki.momiji.design.PullRefresh

private val HOME_PULL_LIMIT_DP = 56.dp

/**
 * Keep Home's pull gesture state and give a tick at its threshold.
 *
 * @param isBusy Whether a refresh is active and blocks a new pull.
 * @param refresh Action to run on release after a full pull.
 * @return Gesture state for nested scrolling and drag feedback.
 */
@Composable
internal fun rememberHomePull(
    isBusy: Boolean,
    refresh: () -> Unit
): PullRefresh {
    val call by rememberUpdatedState(refresh)
    val busy by rememberUpdatedState(isBusy)
    val haptic by rememberUpdatedState(LocalHapticFeedback.current)
    val scope = rememberCoroutineScope()
    val limit = with(LocalDensity.current) { HOME_PULL_LIMIT_DP.toPx() }
    return remember(limit, scope) {
        PullRefresh(limit, scope, { !busy }, {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }) { call() }
    }
}

/**
 * Give Home's scrolling list a pull gesture and a screen reader action.
 *
 * @param pull Gesture state to connect to nested scrolling.
 * @param busy Whether to hide refresh from accessibility actions.
 * @param refresh Action to run when a screen reader requests refresh.
 * @return Modifier with gesture handling and idle refresh semantics.
 */
@Composable
internal fun Modifier.homeRefresh(
    pull: PullRefresh,
    busy: Boolean,
    refresh: () -> Unit
): Modifier {
    val label = stringResource(R.string.refresh_home)
    return nestedScroll(pull).semantics {
        if (!busy) {
            customActions = listOf(
                CustomAccessibilityAction(label) {
                    refresh()
                    true
                }
            )
        }
    }
}

/**
 * Choose what Home shows during a pull, check, or completed refresh.
 *
 * If a pull overlaps a result, keep that result available to announce.
 *
 * @param state Phase of Home's refresh.
 * @param pull Gesture state that supplies progress toward release.
 * @return Status to show, or null when idle without a pull or when a
 *     check has no site count yet.
 */
@Composable
internal fun refreshPill(state: HomeRefreshState, pull: PullRefresh) =
    when (state) {
        HomeRefreshState.Idle -> pullStatus(pull)

        is HomeRefreshState.Finished -> {
            val pill = resultPill(state)
            pullStatus(pull)?.copy(announcement = pill.text) ?: pill
        }

        is HomeRefreshState.Checking -> state.sites?.let { n ->
            PillStatus(
                pluralStringResource(R.plurals.refresh_checking, n, n),
                PillMark.Busy
            )
        }
    }

@Composable
private fun pullStatus(pull: PullRefresh): PillStatus? {
    val label by remember(pull) {
        derivedStateOf {
            when {
                pull.share >= 1f -> R.string.refresh_release
                pull.share > 0f -> R.string.refresh_pull
                else -> null
            }
        }
    }
    val id = label ?: return null
    val mark = remember(pull) { PillMark.Pull { pull.share } }
    return PillStatus(stringResource(id), mark)
}

@Composable
private fun resultPill(result: HomeRefreshState.Finished) =
    when (result.result) {
        RefreshResult.Found -> PillStatus(
            pluralStringResource(
                R.plurals.news_chapters,
                result.count,
                result.count
            ),
            PillMark.Found
        )

        RefreshResult.Failed -> PillStatus(
            pluralStringResource(
                R.plurals.refresh_unreachable,
                result.count,
                result.count
            ),
            PillMark.Failed
        )

        RefreshResult.UpToDate -> PillStatus(
            stringResource(R.string.refresh_up_to_date),
            PillMark.Quiet
        )
    }
