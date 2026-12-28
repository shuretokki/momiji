package io.github.shuretokki.sonnet

import android.app.UiModeManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.lifecycle.lifecycleScope
import io.github.shuretokki.sonnet.appearance.Mode
import io.github.shuretokki.sonnet.appearance.appearanceStore
import io.github.shuretokki.sonnet.design.MotionChoice
import io.github.shuretokki.sonnet.navigation.SonnetApp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(InternalComposeUiApi::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val motion = MotionChoice(contentResolver)
        val _ = lifecycleScope.launch {
            appearanceStore.data.collect { motion.less = it.lessMotion }
        }
        val _ = lifecycleScope.launch {
            appearanceStore.data.map { it.mode }.distinctUntilChanged()
                .collect(::saveStartMode)
        }
        val view = ComposeView(this)
        view.setParentCompositionContext(
            window.decorView.createLifecycleAwareWindowRecomposer(
                motion,
                lifecycle
            )
        )
        view.setContent { SonnetApp() }
        setContentView(view)
    }

    /**
     * Keep this mode for our next start screen.
     *
     * Android draws that screen before our code runs. Versions before
     * 12 cannot store a mode, and follow their system setting.
     *
     * @param mode Choice from Appearance settings.
     */
    private fun saveStartMode(mode: Mode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        getSystemService(UiModeManager::class.java)
            .setApplicationNightMode(
                when (mode) {
                    Mode.System -> UiModeManager.MODE_NIGHT_AUTO
                    Mode.Light -> UiModeManager.MODE_NIGHT_NO
                    Mode.Dark -> UiModeManager.MODE_NIGHT_YES
                }
            )
    }
}
