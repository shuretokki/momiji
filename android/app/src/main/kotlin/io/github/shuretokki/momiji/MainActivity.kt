package io.github.shuretokki.momiji

import android.app.UiModeManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.lifecycle.lifecycleScope
import io.github.shuretokki.momiji.appearance.Mode
import io.github.shuretokki.momiji.appearance.appearanceStore
import io.github.shuretokki.momiji.design.MotionChoice
import io.github.shuretokki.momiji.navigation.MomijiApp
import io.github.shuretokki.momiji.navigation.NavigationState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val BACK_STACK_KEY = "navigation"

@OptIn(InternalComposeUiApi::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val saved = savedStateRegistry.consumeRestoredStateForKey(
            BACK_STACK_KEY
        )
        val nav = NavigationState(saved?.getString(BACK_STACK_KEY))
        savedStateRegistry.registerSavedStateProvider(BACK_STACK_KEY) {
            Bundle().apply { putString(BACK_STACK_KEY, nav.snapshot()) }
        }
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
        view.setContent { MomijiApp(nav) }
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
