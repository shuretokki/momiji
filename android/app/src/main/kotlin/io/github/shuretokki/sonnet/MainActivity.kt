package io.github.shuretokki.sonnet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.lifecycle.lifecycleScope
import io.github.shuretokki.sonnet.appearance.appearanceStore
import io.github.shuretokki.sonnet.design.MotionChoice
import io.github.shuretokki.sonnet.navigation.SonnetApp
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
}
