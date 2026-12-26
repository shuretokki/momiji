package io.github.shuretokki.sonnet.browse

import androidx.compose.foundation.layout.Column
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
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ActionRow
import io.github.shuretokki.sonnet.design.DialogChoices
import io.github.shuretokki.sonnet.design.DialogText
import io.github.shuretokki.sonnet.design.SonnetDialog
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.source
import io.github.shuretokki.sonnet.shared.Dimens
import io.github.shuretokki.sonnet.verify.VerificationDialog
import io.github.shuretokki.sonnet.verify.parseVerificationUrl
import io.github.shuretokki.sonnet.verify.supportsAccounts
import kotlinx.coroutines.launch
import okhttp3.HttpUrl

/** Let a person use their own account on a plugin's site. */
@Composable
internal fun SignInCard(
    plugin: InstalledPlugin,
    preferences: PluginPreferences,
    modifier: Modifier = Modifier
) {
    val url = parseVerificationUrl(plugin.site) ?: return
    val scope = rememberCoroutineScope()
    var open by rememberSaveable { mutableStateOf(false) }
    val on = plugin.hosts.signedIn

    fun signOut() {
        val _ = scope.launch { preferences.signOut(plugin) }
    }
    val supported by produceState(on) { value = supportsAccounts() }
    if (!supported) return
    Column(modifier) {
        ActionRow(
            R.drawable.ph_sign_in,
            stringResource(
                if (on) R.string.sign_in_page else R.string.sign_in
            ),
            { open = true },
            Modifier.pluginCardRow(first = true, last = !on)
        )
        if (on) {
            ActionRow(
                R.drawable.ph_sign_out,
                stringResource(R.string.sign_out),
                ::signOut,
                Modifier.pluginCardRow(first = false, last = true)
            )
        }
        SignInNote(plugin.site.siteName())
    }
    if (open) {
        SignInSteps(
            url,
            plugin,
            onSignIn = {
                val _ = scope.launch { preferences.signIn(plugin) }
            },
            onGiveUp = { if (!on) signOut() }
        ) { open = false }
    }
}

/** Show a site's own pages, then ask whether a sign-in worked. */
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
    SonnetDialog(
        signInChoices,
        onAnswer,
        onDismiss = { onAnswer(false) }
    ) {
        DialogText(
            stringResource(R.string.confirm_sign_in, site),
            stringResource(R.string.confirm_sign_in_note)
        )
    }

@Composable
private fun SignInNote(site: String) = Text(
    stringResource(R.string.sign_in_note, site),
    Modifier.padding(Dimens.spaceMd, Dimens.spaceSm),
    color = SonnetTheme.colors.textSoft,
    style = SonnetTheme.text.note
)
