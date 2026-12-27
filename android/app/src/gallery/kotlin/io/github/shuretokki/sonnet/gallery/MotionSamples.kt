package io.github.shuretokki.sonnet.gallery

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import io.github.shuretokki.sonnet.design.FadeMark
import io.github.shuretokki.sonnet.design.FoldRow
import io.github.shuretokki.sonnet.design.PictureFade
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.Timing
import io.github.shuretokki.sonnet.design.TurnCaret
import io.github.shuretokki.sonnet.design.dockFadeSpring
import io.github.shuretokki.sonnet.design.foldHeight
import io.github.shuretokki.sonnet.design.foldProgress
import io.github.shuretokki.sonnet.design.foldSpring
import io.github.shuretokki.sonnet.design.menuFadeSpring
import io.github.shuretokki.sonnet.design.pageFadeSpring
import io.github.shuretokki.sonnet.design.pageSlideSpring
import io.github.shuretokki.sonnet.design.pulse
import io.github.shuretokki.sonnet.design.shapeHeight
import io.github.shuretokki.sonnet.design.timedFade
import io.github.shuretokki.sonnet.shared.Dimens

internal val motionSamples = listOf(
    Sample(
        "Springs",
        "Anything that moves or changes size. Each name says where."
    ) {
        MotionToggle { shown ->
            MotionBox("menuFadeSpring", shown, fadeIn(menuFadeSpring))
            MotionBox("dockFadeSpring", shown, fadeIn(dockFadeSpring))
            MotionBox("pageFadeSpring", shown, fadeIn(pageFadeSpring))
            MotionBox(
                "pageSlideSpring",
                shown,
                slideInHorizontally(pageSlideSpring) { it }
            )
            val fold = expandVertically(foldSpring)
            MotionBox("foldSpring", shown, fold)
        }
    },
    Sample("timedFade", "Fades with a fixed length from Timing.") {
        MotionToggle { shown ->
            val fades = listOf(
                "PAGE_FADE_MS" to Timing.PAGE_FADE_MS,
                "PAGE_LEAVE_MS" to Timing.PAGE_LEAVE_MS,
                "COVER_FADE_MS" to Timing.COVER_FADE_MS,
                "REVEAL_MS" to Timing.REVEAL_MS
            )
            for ((name, len) in fades) {
                MotionBox(name, shown, fadeIn(timedFade(len)))
            }
        }
    },
    Sample(
        "pressFeedback",
        "Buttons have it already. Add it to a tile of your own."
    ) {
        var taps by remember { mutableIntStateOf(0) }
        SonnetButton("Hold or tap ($taps taps)", { taps++ })
    },
    Sample("FoldRow", "Fold and fade a row as it comes and goes.") {
        MotionToggle { shown ->
            FoldRow("Optional row".takeIf { shown }) {
                Text(it, color = SonnetTheme.colors.text)
            }
        }
    },
    Sample(
        "foldHeight",
        "Shorten a tall part with foldProgress. Rows below follow."
    ) {
        MotionToggle { shown ->
            val short = with(LocalDensity.current) {
                Dimens.spaceLg.roundToPx()
            }
            val fold = foldProgress(shown)
            MotionSwatch(Modifier.foldHeight({ short }, fold))
            Text("Row below", color = SonnetTheme.colors.text)
        }
    },
    Sample("FadeMark", "Fade a small mark when its state changes.") {
        MotionToggle { shown ->
            FadeMark(Unit.takeIf { shown }) { MotionSwatch() }
        }
    },
    Sample("PictureFade", "Fade a picture edge below its bounds.") {
        val edge = remember {
            val argb = intArrayOf(
                Color.Blue.toArgb(),
                Color.Red.toArgb()
            )
            Bitmap.createBitmap(argb, 2, 1, Bitmap.Config.ARGB_8888)
                .asImageBitmap()
        }
        MotionToggle { shown ->
            val mod = Modifier.fillMaxWidth()
                .shapeHeight(Dimens.spaceXl)
            Box(mod) { PictureFade(edge.takeIf { shown }, mod) }
        }
    },
    Sample("TurnCaret", "Turn a caret when a row opens.") {
        MotionToggle { shown -> TurnCaret(shown) }
    },
    Sample("pulse", "Skeletons, while content loads.") {
        MotionSwatch(Modifier.pulse())
    }
)

@Composable
private fun MotionToggle(boxes: @Composable (Boolean) -> Unit) {
    var shown by remember { mutableStateOf(false) }
    val gap = Arrangement.spacedBy(Dimens.spaceSm)
    Column(verticalArrangement = gap) {
        SonnetButton("Toggle boxes", { shown = !shown })
        boxes(shown)
    }
}

@Composable
private fun MotionBox(
    name: String,
    shown: Boolean,
    enter: EnterTransition
) {
    Text(name, color = SonnetTheme.colors.text)
    val exit = ExitTransition.None
    AnimatedVisibility(shown, enter = enter, exit = exit) {
        MotionSwatch()
    }
}

@Composable
private fun MotionSwatch(modifier: Modifier = Modifier) = Box(
    modifier.size(Dimens.spaceXl).background(SonnetTheme.colors.action)
)
