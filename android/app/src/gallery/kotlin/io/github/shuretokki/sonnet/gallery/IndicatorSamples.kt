package io.github.shuretokki.sonnet.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.LoadingBar
import io.github.shuretokki.sonnet.design.PillMark
import io.github.shuretokki.sonnet.design.PillStatus
import io.github.shuretokki.sonnet.design.ProgressRing
import io.github.shuretokki.sonnet.design.SonnetDivider
import io.github.shuretokki.sonnet.design.Spinner
import io.github.shuretokki.sonnet.design.SpinnerSize
import io.github.shuretokki.sonnet.design.StatusPill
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
    Sample("StatusPill", "Show progress or results in a fixed strip.") {
        Column(
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
        ) {
            val pull = stringResource(R.string.refresh_pull)
            val busy = pluralStringResource(
                R.plurals.refresh_checking,
                4,
                4
            )
            val found = pluralStringResource(
                R.plurals.news_chapters,
                3,
                3
            )
            val fail = pluralStringResource(
                R.plurals.refresh_unreachable,
                2,
                2
            )
            val drag = PillMark.Pull { FINISHED_SHARE }
            StatusPill(PillStatus(pull, drag))
            StatusPill(PillStatus(busy, PillMark.Busy))
            StatusPill(PillStatus(found, PillMark.Found))
            StatusPill(PillStatus(fail, PillMark.Failed))
        }
    },
    Sample("LoadingBar", "Show a wait across a row or sheet.") {
        LoadingBar()
    },
    Sample("SonnetDivider", "Separate groups of related items.") {
        SonnetDivider()
    }
)
