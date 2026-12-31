package io.github.shuretokki.momiji.gallery

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.momiji.design.COVER_TEXT_START
import io.github.shuretokki.momiji.design.FadeMark
import io.github.shuretokki.momiji.design.FoldRow
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PictureFade
import io.github.shuretokki.momiji.design.Timing
import io.github.shuretokki.momiji.design.TurnCaret
import io.github.shuretokki.momiji.design.coverOpacity
import io.github.shuretokki.momiji.design.dockFadeSpring
import io.github.shuretokki.momiji.design.foldHeight
import io.github.shuretokki.momiji.design.foldProgress
import io.github.shuretokki.momiji.design.foldSpring
import io.github.shuretokki.momiji.design.menuFadeSpring
import io.github.shuretokki.momiji.design.pageFadeSpring
import io.github.shuretokki.momiji.design.pageMoveSpring
import io.github.shuretokki.momiji.design.pageSlideSpring
import io.github.shuretokki.momiji.design.pulse
import io.github.shuretokki.momiji.design.shapeHeight
import io.github.shuretokki.momiji.design.timedFade
import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.navigation.ContinueReading
import io.github.shuretokki.momiji.navigation.Home
import io.github.shuretokki.momiji.navigation.SplitBar
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.shared.Dimens

internal val motionSamples = listOf(
    Sample(
        "SplitBar",
        "Tap a tab or hold Continue to pick a reading place."
    ) { SplitBarSample() },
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
    Sample("coverOpacity", "Reveal a title as its cover settles.") {
        MotionToggle { shown ->
            val move = animateFloatAsState(
                if (shown) 1f else 0f,
                pageMoveSpring,
                label = "Cover progress"
            )
            Text(
                "Title",
                Modifier.graphicsLayer {
                    alpha = coverOpacity(move.value, COVER_TEXT_START)
                }
            )
        }
    },
    Sample("timedFade", "Fades with a fixed length from Timing.") {
        MotionToggle { shown ->
            val fades = listOf(
                "PAGE_FADE_MS" to Timing.PAGE_FADE_MS,
                "PAGE_LEAVE_MS" to Timing.PAGE_LEAVE_MS,
                "COVER_FADE_MS" to Timing.COVER_FADE_MS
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
        MomijiButton("Hold or tap ($taps taps)", { taps++ })
    },
    Sample("FoldRow", "Fold and fade a row as it comes and goes.") {
        MotionToggle { shown ->
            FoldRow("Optional row".takeIf { shown }) {
                Text(it, color = MomijiTheme.colors.text)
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
            Text("Row below", color = MomijiTheme.colors.text)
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
private fun SplitBarSample() {
    var tab by remember { mutableStateOf<NavKey>(Home) }
    var homeCardVisible by remember { mutableStateOf(false) }
    var titles by remember {
        val src = SourceKey("https://example.org/list", "gallery")
        mutableStateOf(
            listOf("Pepper & Carrot", "Morning Pages").map {
                NovelRecord(
                    NovelKey(src, NovelPath(it)),
                    it,
                    "Gallery",
                    place = ReadingPlace(
                        ChapterPath("/1"),
                        "Chapter 1",
                        1
                    )
                )
            }
        )
    }
    Column {
        SplitBar(
            tab,
            { tab = it },
            ContinueReading(titles, homeCardVisible) {
                titles =
                    listOf(it) + titles.filter { other -> other != it }
            }
        )
        MomijiButton(
            "Toggle Home card",
            { homeCardVisible = !homeCardVisible }
        )
    }
}

@Composable
private fun MotionToggle(boxes: @Composable (Boolean) -> Unit) {
    var shown by remember { mutableStateOf(false) }
    val gap = Arrangement.spacedBy(Dimens.spaceSm)
    Column(verticalArrangement = gap) {
        MomijiButton("Toggle boxes", { shown = !shown })
        boxes(shown)
    }
}

@Composable
private fun MotionBox(
    name: String,
    shown: Boolean,
    enter: EnterTransition
) {
    Text(name, color = MomijiTheme.colors.text)
    val exit = ExitTransition.None
    AnimatedVisibility(shown, enter = enter, exit = exit) {
        MotionSwatch()
    }
}

@Composable
private fun MotionSwatch(modifier: Modifier = Modifier) = Box(
    modifier.size(Dimens.spaceXl).background(MomijiTheme.colors.action)
)
