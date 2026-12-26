package io.github.shuretokki.sonnet.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import io.github.shuretokki.sonnet.design.LoadingBar
import io.github.shuretokki.sonnet.design.ProgressRing
import io.github.shuretokki.sonnet.design.SonnetDivider
import io.github.shuretokki.sonnet.design.Spinner
import io.github.shuretokki.sonnet.design.SpinnerSize
import io.github.shuretokki.sonnet.shared.Dimens

private const val FINISHED_SHARE = 0.6f

internal val indicatorSamples = listOf(
    Sample("Spinner", "Show a wait beside text or on its own.") {
        Row(
            horizontalArrangement = Arrangement.spacedBy(
                Dimens.spaceMd
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spinner()
            Spinner(size = SpinnerSize.Page)
        }
    },
    Sample("ProgressRing", "Show how much of a task is done.") {
        ProgressRing({ FINISHED_SHARE })
    },
    Sample("LoadingBar", "Show a wait across a row or sheet.") {
        LoadingBar()
    },
    Sample("SonnetDivider", "Separate groups of related items.") {
        SonnetDivider()
    }
)
