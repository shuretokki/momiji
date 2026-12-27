package io.github.shuretokki.sonnet.design

import android.content.ContentResolver
import android.provider.Settings
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * Stop animations when a phone or a person asks for less motion.
 *
 * @param resolver Reads Android's animator duration setting.
 */
internal class MotionChoice(private val resolver: ContentResolver) :
    MotionDurationScale {
    var less = false

    override val scaleFactor
        get() = if (less) {
            0f
        } else {
            Settings.Global.getFloat(
                resolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }
}

internal object NoVibration : HapticFeedback {
    override fun performHapticFeedback(
        hapticFeedbackType: HapticFeedbackType
    ) = Unit
}
