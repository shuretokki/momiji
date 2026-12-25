package io.github.shuretokki.sonnet.reader

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.design.ProblemNotice
import io.github.shuretokki.sonnet.design.SonnetColors
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.ValueSlider
import io.github.shuretokki.sonnet.design.outlined
import io.github.shuretokki.sonnet.shared.Dimens
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class Sheet { Chapters, Settings }

@Composable
internal fun ReaderTopBar(title: String, onBack: () -> Unit) = Row(
    Modifier.fillMaxWidth().background(SonnetTheme.colors.page)
        .statusBarsPadding().padding(Dimens.spaceMd, Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceMd),
    Alignment.CenterVertically
) {
    SonnetIconButton(
        R.drawable.ph_arrow_left,
        stringResource(R.string.back),
        onBack,
        mirrorInRtl = true
    )
    Text(
        title,
        color = SonnetTheme.colors.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.body
    )
}

@Composable
internal fun ReaderControls(
    state: ReaderState,
    settings: ReaderSettings,
    app: SonnetColors,
    place: LazyListState,
    actions: ReaderActions
) {
    var sheet by rememberSaveable { mutableStateOf<Sheet?>(null) }
    val shape = SonnetTheme.shapes.large
    Column(
        Modifier.navigationBarsPadding().padding(Dimens.spaceMd)
            .fillMaxWidth()
            .background(SonnetTheme.colors.page, shape)
            .background(SonnetTheme.colors.card, shape).outlined(shape)
            .padding(Dimens.spaceSm)
    ) {
        PlaceRow(state, place, actions::move)
        Row {
            SheetButton(R.drawable.ph_list, R.string.chapters_title) {
                sheet = Sheet.Chapters
            }
            SheetButton(R.drawable.ph_text_aa, R.string.settings) {
                sheet = Sheet.Settings
            }
        }
    }
    when (sheet) {
        Sheet.Chapters -> ChapterSheet(state, actions) { sheet = null }

        Sheet.Settings ->
            ReaderSheet(settings, app, actions::edit) { sheet = null }

        null -> Unit
    }
}

@Composable
private fun PlaceRow(
    state: ReaderState,
    place: LazyListState,
    onMove: (Int) -> Unit
) = Row(verticalAlignment = Alignment.CenterVertically) {
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.place_in_chapter)
    val share by remember(place) {
        derivedStateOf {
            val last = (place.layoutInfo.totalItemsCount - 1)
                .coerceAtLeast(1)
            val first = place.firstVisibleItemIndex.toFloat()
            if (place.canScrollForward) first / last else 1f
        }
    }
    StepButton(state, -1, onMove)
    ValueSlider(
        share,
        label,
        {
            val last = place.layoutInfo.totalItemsCount - 1
            val _ = scope.launch {
                val item = (it * last).roundToInt().coerceAtLeast(0)
                place.scrollToItem(item)
            }
        },
        Modifier.weight(1f)
    )
    StepButton(state, 1, onMove)
}

@Composable
private fun StepButton(
    state: ReaderState,
    step: Int,
    onMove: (Int) -> Unit
) {
    val (icon, label) = if (step > 0) {
        R.drawable.ph_caret_right_bold to R.string.next_chapter
    } else {
        R.drawable.ph_caret_left_bold to R.string.previous_chapter
    }
    val colors = IconButtonDefaults.iconButtonColors(
        contentColor = SonnetTheme.colors.text
    )
    IconButton(
        { onMove(step) },
        enabled = state.canMove(step),
        colors = colors
    ) { Icon(painterResource(icon), stringResource(label)) }
}

@Composable
private fun SheetButton(
    @DrawableRes icon: Int,
    label: Int,
    onClick: () -> Unit
) = TextButton(onClick) {
    Icon(painterResource(icon), null)
    Text(
        stringResource(label),
        Modifier.padding(start = Dimens.spaceSm)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChapterSheet(
    state: ReaderState,
    actions: ReaderActions,
    onDismiss: () -> Unit
) = ModalBottomSheet(onDismiss) {
    when (val load = state.listLoad) {
        LoadState.Loading -> LinearProgressIndicator(
            Modifier.fillMaxWidth().padding(Dimens.spaceMd)
        )

        is LoadState.Failed -> ProblemNotice(
            load.error,
            state.sourceName,
            actions::retry,
            actions::answerHosts
        )

        is LoadState.Ready -> ChapterLinks(state) {
            actions.open(it)
            onDismiss()
        }
    }
}

@Composable
private fun ChapterLinks(state: ReaderState, onOpen: (String) -> Unit) {
    val links = state.list.chapters
    val here = links.indexOfFirst { it.path == state.path }
    val place = rememberLazyListState(here.coerceAtLeast(0))
    LazyColumn(state = place) {
        items(links, { it.path }) { link ->
            val color = if (link.path == state.path) {
                SonnetTheme.colors.raised
            } else {
                SonnetTheme.colors.card
            }
            Text(
                link.name,
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .background(color)
                    .clickable(role = Role.Button) { onOpen(link.path) }
                    .padding(Dimens.spaceMd, 12.dp),
                color = SonnetTheme.colors.text,
                style = SonnetTheme.text.body
            )
        }
    }
}
