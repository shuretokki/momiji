package io.github.shuretokki.sonnet.browse

import io.github.shuretokki.sonnet.plugin.PluginDetails
import io.github.shuretokki.sonnet.plugin.healthTestPlugin
import org.junit.Assert.assertEquals
import org.junit.Test

class SignInCardTest {
    @Test
    fun signInControl_usesDeclarationAndSignInState() {
        val cases = mapOf(
            null to SignInControl.Prompt,
            false to SignInControl.Hidden,
            true to SignInControl.Actions
        )
        for ((has, mode) in cases) {
            val meta = PluginDetails(hasAccounts = has)
            val p = healthTestPlugin.copy(details = meta)
            assertEquals(mode, p.signInControl)
            val on = p.signedIn(true).signInControl
            assertEquals(SignInControl.Actions, on)
        }
    }
}
