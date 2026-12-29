package io.github.shuretokki.momiji.reader

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageBack
import io.github.shuretokki.momiji.reader.comic.ComicSettings
import io.github.shuretokki.momiji.shared.Dimens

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
 * Preview picture settings with bundled pages and a fixed credit.
 *
 * @param comic Width, spacing, color, and dimming to display.
 * @param modifier Available room for this preview and its credit.
 * @param insets Space for controls above and below scrolling pages.
 */
@Composable
internal fun ComicPreview(
    comic: ComicSettings,
    modifier: Modifier = Modifier,
    insets: PaddingValues = PaddingValues()
) {
    val c = MomijiTheme.colors
    Column(modifier) {
        Text(
            stringResource(
                R.string.comic_preview_credit,
                stringResource(R.string.comic_preview_title),
                stringResource(R.string.comic_preview_author)
            ),
            Modifier.fillMaxWidth().background(c.page).padding(
                horizontal = Dimens.spaceMd,
                vertical = Dimens.spaceSm
            ),
            color = c.text,
            style = MomijiTheme.text.note,
            textAlign = TextAlign.Center
        )
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth()
                .background(comic.color.shade ?: c.page),
            contentPadding = insets,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(comic.gapDp.dp)
        ) {
            item { PreviewPage(comic, R.drawable.comic_sample_6, 1) }
            item { PreviewPage(comic, R.drawable.comic_sample_7, 2) }
        }
    }
}

@Composable
private fun PreviewPage(
    comic: ComicSettings,
    @DrawableRes id: Int,
    page: Int
) {
    val art = painterResource(id)
    val size = art.intrinsicSize
    Image(
        painter = art,
        contentDescription = stringResource(
            R.string.comic_preview_page,
            page
        ),
        modifier = Modifier.fillMaxWidth(comic.widthFraction)
            .aspectRatio(size.width / size.height)
            .drawWithContent {
                drawContent()
                drawRect(Color.Black, alpha = comic.dimFraction)
            },
        contentScale = ContentScale.Fit
    )
}
