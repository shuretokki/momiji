package io.github.shuretokki.momiji.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageBack
import io.github.shuretokki.momiji.reader.comic.ComicSettings

private const val PANEL_ASPECT_RATIO = 3f
private const val SUN_RADIUS_SHARE = 0.13f
private const val SUN_X_SHARE = 0.28f
private const val SUN_Y_SHARE = 0.35f
private const val RIDGE_START_Y_SHARE = 0.85f
private const val RIDGE_PEAK_Y_SHARE = 0.22f
private const val RIDGE_END_Y_SHARE = 0.62f
private const val FIRST_PEAK_X_SHARE = 0.74f
private const val SECOND_PEAK_X_SHARE = 0.26f

/**
 * Show sample pictures below navigation without loading a chapter.
 *
 * @param comic Picture settings to preview.
 * @param insets Space for navigation above and a sheet below.
 * @param onBack Leaves this preview on Back.
 */
@Composable
internal fun ComicSample(
    comic: ComicSettings,
    insets: PaddingValues,
    onBack: () -> Unit
) {
    val app = MomijiTheme.colors
    SystemBars(hidden = false, dark = app.dark, darkAfter = app.dark)
    Box(Modifier.fillMaxSize().background(app.page)) {
        ComicPreview(
            comic,
            Modifier.fillMaxSize()
                .padding(top = insets.calculateTopPadding()),
            PaddingValues(bottom = insets.calculateBottomPadding())
        )
        PageBack(
            onBack,
            Modifier.statusBarsPadding().displayCutoutPadding()
        )
    }
}

/**
 * Preview picture settings without loading a chapter.
 *
 * @param comic Width, spacing, color, and dimming to display.
 * @param modifier Available room for this scrolling preview.
 * @param insets Space for controls above and below these panels.
 */
@Composable
internal fun ComicPreview(
    comic: ComicSettings,
    modifier: Modifier = Modifier,
    insets: PaddingValues = PaddingValues()
) {
    val c = MomijiTheme.colors
    LazyColumn(
        modifier.background(comic.color.shade ?: c.page),
        contentPadding = insets,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(comic.gapDp.dp)
    ) {
        item { PreviewPanel(comic, FIRST_PEAK_X_SHARE) }
        item { PreviewPanel(comic, SECOND_PEAK_X_SHARE) }
    }
}

@Composable
private fun PreviewPanel(comic: ComicSettings, peak: Float) {
    val c = MomijiTheme.colors
    val mod = Modifier.fillMaxWidth(comic.widthFraction)
        .aspectRatio(PANEL_ASPECT_RATIO)
    Canvas(mod) {
        drawRect(c.hero)
        drawCircle(
            c.onHero,
            size.height * SUN_RADIUS_SHARE,
            Offset(size.width * SUN_X_SHARE, size.height * SUN_Y_SHARE)
        )
        val ridge = Path().apply {
            moveTo(0f, size.height * RIDGE_START_Y_SHARE)
            lineTo(size.width * peak, size.height * RIDGE_PEAK_Y_SHARE)
            lineTo(size.width, size.height * RIDGE_END_Y_SHARE)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(ridge, c.page)
        drawRect(Color.Black, alpha = comic.dimFraction)
    }
}
