package io.github.shuretokki.sonnet.home

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.AnchoredMenu
import io.github.shuretokki.sonnet.design.CountBadge
import io.github.shuretokki.sonnet.design.IconCapsule
import io.github.shuretokki.sonnet.design.LinkRow
import io.github.shuretokki.sonnet.design.PlainIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.WelcomeTop
import io.github.shuretokki.sonnet.library.ShelfKind
import io.github.shuretokki.sonnet.shared.Dimens
import java.time.LocalTime

private val MORNING = 5..11
private val AFTERNOON = 12..17
private val BADGE_START = 18.dp
private val BADGE_TOP = 7.dp
private val NEWS_WIDTH = 318.dp

@Composable
internal fun HomeTop(state: HomeState, callbacks: HomeCallbacks) {
    var hour by remember { mutableIntStateOf(LocalTime.now().hour) }
    LifecycleResumeEffect(Unit) {
        hour = LocalTime.now().hour
        onPauseOrDispose {}
    }
    val chapters = state.shelf.fresh.sumOf { it.newCount }
    val news = pluralStringResource(
        R.plurals.news_chapters,
        chapters,
        chapters
    )
    WelcomeTop(
        stringResource(greeting(hour)),
        news.takeIf { chapters > 0 },
        Modifier.padding(horizontal = Dimens.spaceMd)
    ) { HomeNews(state, callbacks) }
}

@StringRes
internal fun greeting(hour: Int) = when (hour) {
    in MORNING -> R.string.good_morning
    in AFTERNOON -> R.string.good_afternoon
    else -> R.string.good_evening
}

@Composable
private fun HomeNews(state: HomeState, callbacks: HomeCallbacks) {
    val count = state.newsCount
    AnchoredMenu(anchor = { open ->
        IconCapsule {
            NewsBell(count, open)
            PlainIconButton(
                R.drawable.ph_magnifying_glass,
                stringResource(R.string.search_novels),
                callbacks.onSearch
            )
        }
    }, width = NEWS_WIDTH) { close ->
        if (count == 0) NoNews()
        val fresh = state.shelf.fresh
        FreshNews(fresh.size, fresh.sumOf { it.newCount }) {
            close()
            callbacks.shelf.onList(ShelfKind.New)
        }
        val names = state.updates.joinToString { it.name }
        UpdateNews(state.updates.size, names) {
            close()
            callbacks.onPlugins()
        }
        for (p in state.offers.needsCheck) {
            LinkRow(
                R.drawable.ph_warning_circle,
                stringResource(R.string.news_check, p.name),
                stringResource(R.string.news_open_once)
            ) {
                close()
                callbacks.onSource(p)
            }
        }
    }
}

@Composable
private fun NoNews() = Text(
    stringResource(R.string.no_news),
    Modifier.padding(Dimens.spaceMd),
    color = SonnetTheme.colors.textSoft,
    style = SonnetTheme.text.note
)

@Composable
private fun FreshNews(novels: Int, chapters: Int, open: () -> Unit) {
    if (novels == 0) return
    LinkRow(
        R.drawable.ph_book_open,
        pluralStringResource(
            R.plurals.news_chapters,
            chapters,
            chapters
        ),
        pluralStringResource(R.plurals.news_saved, novels, novels),
        open
    )
}

@Composable
private fun UpdateNews(count: Int, names: String, open: () -> Unit) {
    if (count == 0) return
    LinkRow(
        R.drawable.ph_arrow_clockwise,
        pluralStringResource(R.plurals.news_updates, count, count),
        names,
        open
    )
}

@Composable
private fun NewsBell(count: Int, onClick: () -> Unit) = Box {
    val label = pluralStringResource(R.plurals.news_count, count, count)
    PlainIconButton(R.drawable.ph_bell, label, onClick)
    CountBadge(
        count,
        Modifier.align(Alignment.TopCenter)
            .padding(start = BADGE_START, top = BADGE_TOP)
    )
}
