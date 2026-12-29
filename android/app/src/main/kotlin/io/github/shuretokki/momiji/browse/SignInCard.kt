package io.github.shuretokki.momiji.browse

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ActionRow
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.DialogChoices
import io.github.shuretokki.momiji.design.DialogText
import io.github.shuretokki.momiji.design.FoldRow
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiDialog
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.cardRow
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.source
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.VerificationDialog
import io.github.shuretokki.momiji.verify.parseVerificationUrl
import io.github.shuretokki.momiji.verify.supportsAccounts
import kotlinx.coroutines.launch
import okhttp3.HttpUrl

/**
 * Let a person use their own account on a plugin's site.
 *
 * Shows nothing if account controls are hidden, if this device lacks
 * account support, or if this site address is invalid.
 *
 * @param plugin Installed plugin whose site and account state apply.
 * @param preferences Records or removes this plugin's sign-in.
 * @param modifier Layout for these controls.
 */
@Composable
internal fun SignInCard(
    plugin: InstalledPlugin,
    preferences: PluginPreferences,
    modifier: Modifier = Modifier
) {
    val url = parseVerificationUrl(plugin.site.text) ?: return
    val scope = rememberCoroutineScope()
    var open by rememberSaveable { mutableStateOf(false) }
    val ok by produceState(plugin.hosts.signedIn) {
        value = supportsAccounts()
    }
    val mode = plugin.signInControl
    val signOut = {
        val _ = scope.launch { preferences.signOut(plugin) }
    }
    FoldRow(Unit.takeIf { ok && mode == SignInControl.Prompt }) {
        SignInPrompt({ open = true }, modifier)
    }
    FoldRow(Unit.takeIf { ok && mode == SignInControl.Actions }) {
        SignInActions(plugin, { open = true }, signOut, modifier)
    }
    if (open && ok && mode != SignInControl.Hidden) {
        SignInSteps(
            url,
            plugin,
            onSignIn = {
                val _ = scope.launch { preferences.signIn(plugin) }
            },
            onGiveUp = { if (!plugin.hosts.signedIn) signOut() }
        ) { open = false }
    }
}

@Composable
private fun SignInPrompt(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) = MomijiButton(
    onOpen,
    modifier.fillMaxWidth(),
    ButtonLook.Plain,
    ButtonSize.Compact
) {
    Text(
        stringResource(R.string.site_has_account),
        color = MomijiTheme.colors.textSoft
    )
}

@Composable
private fun SignInActions(
    plugin: InstalledPlugin,
    onOpen: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val on = plugin.hosts.signedIn
    Column(modifier) {
        ActionRow(
            R.drawable.solar_login_2,
            stringResource(
                if (on) R.string.sign_in_page else R.string.sign_in
            ),
            onOpen,
            Modifier.cardRow(first = true, last = !on)
        )
        FoldRow(Unit.takeIf { on }) {
            ActionRow(
                R.drawable.solar_logout_2,
                stringResource(R.string.sign_out),
                onSignOut,
                Modifier.cardRow(first = false, last = true)
            )
        }
        SignInNote(plugin.site.siteName())
    }
}

@Composable
private fun SignInNote(site: String) = Text(
    stringResource(R.string.sign_in_note, site),
    Modifier.padding(Dimens.spaceMd, Dimens.spaceSm),
    color = MomijiTheme.colors.textSoft,
    style = MomijiTheme.text.note
)

/**
 * Show a site's own pages, then ask whether a sign-in worked.
 *
 * If a person is signed in, finishing a visit skips confirmation.
 *
 * @param url Site address to open for sign-in.
 * @param plugin Plugin that owns this browser profile.
 * @param onSignIn Action after a person confirms a new sign-in.
 * @param onGiveUp Action when a person leaves or declines sign-in.
 * @param onClose Action that closes these steps before reporting.
 */
@Composable
private fun SignInSteps(
    url: HttpUrl,
    plugin: InstalledPlugin,
    onSignIn: () -> Unit,
    onGiveUp: () -> Unit,
    onClose: () -> Unit
) {
    var asking by rememberSaveable { mutableStateOf(false) }
    val leave = {
        onClose()
        onGiveUp()
    }
    if (asking) {
        ConfirmSignIn(plugin.site.siteName()) { signed ->
            if (signed) {
                onClose()
                onSignIn()
            } else {
                leave()
            }
        }
    } else {
        VerificationDialog(url, plugin.source.profile, leave) {
            if (plugin.hosts.signedIn) onClose() else asking = true
        }
    }
}

private val signInChoices =
    DialogChoices(R.string.not_signed_in, R.string.signed_in)

// each site marks a sign-in its own way, and only a person can tell.
@Composable
private fun ConfirmSignIn(site: String, onAnswer: (Boolean) -> Unit) =
    MomijiDialog(
        signInChoices,
        onAnswer,
        onDismiss = { onAnswer(false) }
    ) {
        DialogText(
            stringResource(R.string.confirm_sign_in, site),
            stringResource(R.string.confirm_sign_in_note)
        )
    }

internal enum class SignInControl { Hidden, Prompt, Actions }

internal val InstalledPlugin.signInControl get() = when {
    hosts.signedIn || details?.hasAccounts == true ->
        SignInControl.Actions

    details?.hasAccounts == false -> SignInControl.Hidden

    else -> SignInControl.Prompt
}
