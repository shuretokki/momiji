package io.github.shuretokki.momiji.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.Hold
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageSize
import io.github.shuretokki.momiji.design.PlainIconButton
import io.github.shuretokki.momiji.design.featuredCoverCrop
import io.github.shuretokki.momiji.design.options
import io.github.shuretokki.momiji.design.overCover
import io.github.shuretokki.momiji.design.pressQuiet
import io.github.shuretokki.momiji.design.sharedCover
import io.github.shuretokki.momiji.design.surface
import io.github.shuretokki.momiji.design.titleBrush
import io.github.shuretokki.momiji.library.CoverOrigin
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.ShelfCallbacks
import io.github.shuretokki.momiji.library.matchesKind
import io.github.shuretokki.momiji.library.page
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.picture
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.LabeledName
import io.github.shuretokki.momiji.source.LabeledNote
import io.github.shuretokki.momiji.source.TitleLabelPlace
import io.github.shuretokki.momiji.source.titleLabels

private const val COVER_ORIGIN = "home-cover"
private const val WINDOW_SHARE = 0.42f
private val MIN_COVER = 320.dp
private const val CLEAR_STOP = 0.3f
private const val TOP_SHADE = 0.66f
private const val NAME_SHADE = 0.66f
private const val NOTE_SHADE = 0.92f

/**
 * Pick a title by last reading time within a format.
 *
 * Skip chapter previews.
 *
 * @receiver Saved and started titles available on Home.
 * @param kind Selected format, or null for All.
 * @return Latest matching title, or null if none was started.
 */
internal fun NovelShelf.latestHomeTitle(kind: TitleKind?) =
    history.firstOrNull {
        it.place?.sample == false && kind.matchesKind(it.kind)
    }

/**
 * Add a cover as Home's first scrolling item.
 *
 * @receiver Home list that contains this item and later shelves.
 * @param novel Last title read within this format.
 * @param callbacks Reading, details, and record options actions.
 * @param origin Tracker for which copy of a cover should travel.
 */
internal fun LazyListScope.homeCover(
    novel: NovelRecord,
    callbacks: ShelfCallbacks,
    origin: CoverOrigin
) {
    item("continue:${novel.key}") {
        val actions = HomeCoverActions(
            open = {
                origin.set(COVER_ORIGIN)
                callbacks.onNovel(novel.homeCoverPage())
            },
            read = { callbacks.onRead(novel) },
            hold = options { callbacks.onHold(novel) }
        )
        val key = novel.key.source.coverKey(novel.key.path)
        HomeCover(
            novel,
            actions,
            shareKey = key.takeIf { origin.isFrom(COVER_ORIGIN) }
        )
    }
}

/**
 * Keep artwork identity on a title route through Back and restoration.
 *
 * @receiver Title featured on Home.
 * @return Title route with a featured origin if artwork is available.
 */
internal fun NovelRecord.homeCoverPage(): NovelPage =
    page().copy(fromHomeCover = !cover.isNullOrBlank())

/**
 * Supply actions for a featured title and its reading controls.
 *
 * @property open Action for a tap on artwork, name, or Chapters.
 * @property read Action for Continue at a saved reading place.
 * @property hold Record options, or null to skip a long press.
 */
internal class HomeCoverActions(
    val open: () -> Unit,
    val read: () -> Unit,
    val hold: Hold? = null
)

/**
 * Draw reading shortcuts over a full-width cover or title gradient.
 *
 * @param novel Record with a name, picture, and reading place.
 * @param actions Open, resume, and long-press actions.
 * @param modifier Layout for this scrolling item.
 * @param shareKey Shared cover key, or null for a standalone cover.
 * @param artwork Local gallery picture, or null to load record artwork.
 */
@Composable
internal fun HomeCover(
    novel: NovelRecord,
    actions: HomeCoverActions,
    modifier: Modifier = Modifier,
    shareKey: String? = null,
    artwork: Painter? = null
) {
    val h = LocalWindowInfo.current.containerSize.height
    val min = with(LocalDensity.current) {
        (h * WINDOW_SHARE).toDp().coerceAtLeast(MIN_COVER)
    }
    val textHeight = remember { mutableIntStateOf(0) }
    val page = MomijiTheme.colors.page
    val inset = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
    val moves = shareKey != null && !novel.cover.isNullOrBlank()
    val fade = Modifier.coverFade(page, coverShade(inset)) {
        textHeight.intValue
    }
    Box(
        modifier.fillMaxWidth().heightIn(min = min)
            .pressQuiet(hold = actions.hold, onClick = actions.open)
    ) {
        HomeArtwork(
            novel,
            artwork,
            shareKey,
            Modifier.matchParentSize(),
            fadeModifier = fade
        )
        CoverCopy(
            novel,
            actions,
            Modifier.align(Alignment.BottomStart)
                .overCover(featured = moves)
                .windowInsetsPadding(inset)
                .padding(top = PageSize.strip + Dimens.spaceXl)
                .padding(horizontal = Dimens.spaceMd)
                .onSizeChanged { textHeight.intValue = it.height }
        )
    }
}

@Composable
@ReadOnlyComposable
private fun coverShade(inset: WindowInsets): Float =
    with(LocalDensity.current) {
        inset.getTop(this) + PageSize.strip.toPx() / 2
    }

@Composable
private fun HomeArtwork(
    novel: NovelRecord,
    artwork: Painter?,
    shareKey: String?,
    modifier: Modifier = Modifier,
    fadeModifier: Modifier = Modifier
) {
    val key = shareKey?.takeUnless { novel.cover.isNullOrBlank() }
    val stage = modifier.sharedCover(key, tile = false, featured = true)
    Box(stage) {
        CoverArtwork(
            novel,
            artwork,
            shareKey.takeIf { key == null },
            Modifier.fillMaxSize()
        )
        val shade = Modifier.matchParentSize()
        val layer = if (key == null) shade.overCover() else shade
        Box(layer.then(fadeModifier))
    }
}

@Composable
private fun CoverArtwork(
    novel: NovelRecord,
    artwork: Painter?,
    shareKey: String?,
    modifier: Modifier = Modifier
) {
    val fill = remember(novel.name) { titleBrush(novel.name) }
    Box(modifier.sharedCover(shareKey, tile = false).background(fill)) {
        if (artwork != null) {
            Image(
                artwork,
                null,
                Modifier.fillMaxSize(),
                featuredCoverCrop,
                ContentScale.Crop
            )
        } else {
            val pic = novel.cover.picture(novel.key.source)?.original()
            if (pic != null) {
                val argb = novel.loadingColor
                val paint = remember(argb) {
                    argb?.let { ColorPainter(Color(it)) }
                }
                AsyncImage(
                    pic,
                    null,
                    Modifier.fillMaxSize(),
                    placeholder = paint,
                    alignment = featuredCoverCrop,
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}

private fun Modifier.coverFade(
    page: Color,
    shade: Float,
    copyHeight: () -> Int
) = drawWithCache {
    val nameTop = (size.height - copyHeight()).coerceAtLeast(1f)
    val clear = (size.height * CLEAR_STOP).coerceAtMost(nameTop - 1f)
    val top = Brush.verticalGradient(
        listOf(
            Color.Black.copy(alpha = TOP_SHADE),
            Color.Transparent
        ),
        startY = shade.coerceAtMost((clear - 1f).coerceAtLeast(0f)),
        endY = clear.coerceAtLeast(1f)
    )
    val copyTop = nameTop / size.height
    val lower = Brush.verticalGradient(
        clear / size.height to page.copy(alpha = 0f),
        copyTop to page.copy(alpha = NAME_SHADE),
        (copyTop + 1f) / 2 to page.copy(alpha = NOTE_SHADE),
        1f to page
    )
    onDrawBehind {
        drawRect(top)
        drawRect(lower)
    }
}

@Composable
private fun CoverCopy(
    novel: NovelRecord,
    actions: HomeCoverActions,
    modifier: Modifier = Modifier
) = Column(modifier, Arrangement.spacedBy(Dimens.spaceXs)) {
    val colors = MomijiTheme.colors
    val label = titleLabels(novel.kind, TitleLabelPlace.Heading)
    LabeledName(
        novel.name,
        label,
        MomijiTheme.text.display,
        maxLines = 3
    )
    LabeledNote(label) {
        Text(
            novel.place?.name.orEmpty(),
            color = colors.textSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MomijiTheme.text.note
        )
    }
    CoverButtons(actions, Modifier.padding(top = Dimens.spaceSm))
}

@Composable
private fun CoverButtons(
    actions: HomeCoverActions,
    modifier: Modifier = Modifier
) = Row(
    modifier,
    horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm),
    verticalAlignment = Alignment.CenterVertically
) {
    MomijiButton(actions.read) {
        Icon(
            painterResource(R.drawable.solar_play_fill),
            null,
            Modifier.size(IconSize.small)
        )
        Text(
            stringResource(R.string.resume),
            Modifier.padding(start = Dimens.spaceXs)
        )
    }
    Box(Modifier.surface(CircleShape, MomijiTheme.colors.card)) {
        PlainIconButton(
            R.drawable.solar_list,
            stringResource(R.string.chapters_title),
            actions.open
        )
    }
}
