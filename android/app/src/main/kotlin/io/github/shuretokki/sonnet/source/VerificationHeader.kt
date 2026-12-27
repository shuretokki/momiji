package io.github.shuretokki.sonnet.source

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
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.LineSize
import io.github.shuretokki.sonnet.design.LoadingBar
import io.github.shuretokki.sonnet.design.PlainIconButton
import io.github.shuretokki.sonnet.design.RowSize
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.shapeHeight
import io.github.shuretokki.sonnet.design.surface
import io.github.shuretokki.sonnet.shared.Dimens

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
    SonnetButton(
        stringResource(R.string.verify_done),
        onDone,
        look = ButtonLook.Quiet,
        size = ButtonSize.Compact
    )
    AddressBar(host, loading, Modifier.weight(1f))
    PlainIconButton(
        R.drawable.ph_arrow_clockwise,
        stringResource(R.string.reload),
        onReload,
        SonnetTheme.colors.action
    )
}

@Composable
private fun AddressBar(
    host: String,
    loading: Boolean,
    modifier: Modifier = Modifier
) {
    val c = SonnetTheme.colors
    val shape = SonnetTheme.shapes.medium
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
                painterResource(R.drawable.ph_lock_simple),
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
                style = SonnetTheme.text.note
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
