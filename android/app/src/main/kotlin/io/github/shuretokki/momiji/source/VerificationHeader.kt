package io.github.shuretokki.momiji.source

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.LineSize
import io.github.shuretokki.momiji.design.LoadingBar
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PlainIconButton
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.shapeHeight
import io.github.shuretokki.momiji.design.surface
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show a browser's host with reload and completion controls.
 *
 * Keep a long host name's ending visible when space runs out.
 *
 * @param host Host name of a displayed or loading page.
 * @param loading Whether to show an activity indicator.
 * @param onReload Action when a person taps Reload.
 * @param onDone Action when a person taps Done.
 */
@Composable
internal fun VerificationHeader(
    host: String,
    loading: Boolean,
    onReload: () -> Unit,
    onDone: () -> Unit
) = Row(
    Modifier.fillMaxWidth()
        .padding(Dimens.spaceMd, Dimens.spaceXs),
    Arrangement.spacedBy(Dimens.spaceSm),
    Alignment.CenterVertically
) {
    MomijiButton(
        stringResource(R.string.verify_done),
        onDone,
        look = ButtonLook.Quiet,
        size = ButtonSize.Compact
    )
    AddressBar(host, loading, Modifier.weight(1f))
    PlainIconButton(
        R.drawable.solar_restart,
        stringResource(R.string.reload),
        onReload,
        MomijiTheme.colors.action
    )
}

@Composable
private fun AddressBar(
    host: String,
    loading: Boolean,
    modifier: Modifier = Modifier
) {
    val c = MomijiTheme.colors
    val shape = MomijiTheme.shapes.medium
    Box(
        modifier.heightIn(min = RowSize.chip).surface(shape, c.raised),
        Alignment.Center
    ) {
        Row(
            Modifier.padding(horizontal = Dimens.spaceSm),
            Arrangement.spacedBy(Dimens.spaceXs),
            Alignment.CenterVertically
        ) {
            Icon(
                painterResource(
                    R.drawable.solar_lock_keyhole_minimalistic
                ),
                null,
                Modifier.size(IconSize.small),
                c.textSoft
            )
            Text(
                host,
                color = c.text,
                maxLines = 1,
                // keep a long name's end, which shows who owns a site.
                overflow = TextOverflow.StartEllipsis,
                style = MomijiTheme.text.note
            )
        }
        if (loading) {
            LoadingBar(
                Modifier.align(Alignment.BottomCenter)
                    .shapeHeight(LineSize.thick),
                track = Color.Transparent
            )
        }
    }
}
