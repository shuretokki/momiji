package io.github.shuretokki.sonnet.source

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.DIALOG_ICON_SIZE
import io.github.shuretokki.sonnet.design.DialogChoices
import io.github.shuretokki.sonnet.design.DialogText
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.PluginIcon
import io.github.shuretokki.sonnet.design.SonnetDialog
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.mirrorInRtl
import io.github.shuretokki.sonnet.design.surface
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Ask whether a plugin may contact its requested hosts.
 *
 * @param sourceName Plugin name shown alongside these hosts.
 * @param request Host access request, with all hosts shown together.
 * @param onAnswer Action that receives true for Allow, false for Deny.
 * @param modifier Layout for this dialog's surface.
 */
@Composable
fun HostApprovalDialog(
    sourceName: String,
    request: HostApprovalNeeded,
    onAnswer: (allowed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) = SonnetDialog(choices, onAnswer, modifier) {
    PluginToSite(sourceName)
    val only = request.hosts.singleOrNull()
    val note = stringResource(R.string.allow_note, sourceName)
    if (only != null) {
        DialogText(stringResource(R.string.allow_site, only), note)
    } else {
        val hosts = request.hosts.sorted().joinToString("\n")
        DialogText(
            stringResource(R.string.allow_sites),
            "$hosts\n\n$note"
        )
    }
}

/** Icon address of a plugin whose page shows now. */
internal val LocalSourceIcon = compositionLocalOf<String?> { null }

private val choices = DialogChoices(R.string.deny, R.string.allow)

@Composable
private fun PluginToSite(sourceName: String) = Row(
    horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm),
    verticalAlignment = Alignment.CenterVertically
) {
    val c = SonnetTheme.colors
    LocalSourceIcon.current?.let { url ->
        PluginIcon(sourceName, url, Modifier.size(DIALOG_ICON_SIZE))
        Icon(
            painterResource(R.drawable.ph_caret_right),
            null,
            Modifier.size(IconSize.small).mirrorInRtl(),
            c.textSoft
        )
    }
    val shape = SonnetTheme.shapes.small
    Box(
        Modifier.size(DIALOG_ICON_SIZE).surface(shape, c.raised),
        Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.ph_globe),
            null,
            Modifier.size(IconSize.large),
            c.text
        )
    }
}
