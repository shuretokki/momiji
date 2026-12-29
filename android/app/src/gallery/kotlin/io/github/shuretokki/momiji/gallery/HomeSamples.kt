package io.github.shuretokki.momiji.gallery

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import io.github.shuretokki.momiji.design.WelcomeMark
import io.github.shuretokki.momiji.home.HomeCover
import io.github.shuretokki.momiji.home.HomeCoverActions
import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.shared.Dimens

internal val homeSamples = listOf(
    Sample("Home cover", "Show reading actions over a cropped cover.") {
        CoverSample("Lanterns on a Winter Sea", WinterSea)
    },
    Sample("Home without artwork", "Use a title gradient.") {
        CoverSample("Paper Lanterns", null)
    },
    Sample(
        "Home with a long title",
        "Allow a heading up to three lines."
    ) {
        CoverSample(
            "Letters from a Lighthouse Beyond Seven Winter Seas",
            WinterSea
        )
    }
)

@Composable
private fun CoverSample(title: String, picture: Painter?) {
    val src = SourceKey("", "gallery")
    val place = ReadingPlace(ChapterPath("chapter-8"), "Chapter 8", 1)
    val novel = NovelRecord(
        NovelKey(src, NovelPath("winter-sea")),
        title,
        "Gallery",
        place = place
    )
    Box {
        HomeCover(novel, HomeCoverActions({}, {}), artwork = picture)
        Box(Modifier.padding(Dimens.spaceMd)) {
            WelcomeMark(Color.White)
        }
    }
}

private object WinterSea : Painter() {
    override val intrinsicSize = Size.Unspecified
    private val moonCenter = Offset(0.68f, 0.24f)

    override fun DrawScope.onDraw() {
        val sky = Color(0xFF16344D)
        val sea = Color(0xFF24686C)
        val rock = Color(0xFF101F38)
        val moon = Color(0xFFFFD691)
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(sky, sea)))
        drawCircle(
            moon,
            w * MOON_RADIUS_SHARE,
            Offset(w * moonCenter.x, h * moonCenter.y)
        )
        val coast = Path().apply {
            moveTo(0f, h * 0.64f)
            lineTo(w * 0.24f, h * 0.35f)
            lineTo(w * 0.63f, h * 0.62f)
            lineTo(w, h * 0.48f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(coast, rock)
    }
}

private const val MOON_RADIUS_SHARE = 0.09f
