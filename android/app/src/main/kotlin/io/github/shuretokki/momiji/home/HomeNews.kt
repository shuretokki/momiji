package io.github.shuretokki.momiji.home

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.AnchoredMenu
import io.github.shuretokki.momiji.design.CountBadge
import io.github.shuretokki.momiji.design.FoldRow
import io.github.shuretokki.momiji.design.IconCapsule
import io.github.shuretokki.momiji.design.LinkRow
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PillStatus
import io.github.shuretokki.momiji.design.PlainIconButton
import io.github.shuretokki.momiji.design.SettingsGear
import io.github.shuretokki.momiji.design.StatusPill
import io.github.shuretokki.momiji.design.WelcomeTop
import io.github.shuretokki.momiji.library.ShelfKind
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.shared.Dimens
import java.time.LocalTime

private val NEWS_WIDTH = 318.dp

/**
 * Show a news bell and a settings shortcut in one capsule.
 *
 * @param state New chapters, plugin updates, and sources to visit.
 * @param callbacks Actions for opening news destinations and settings.
 */
@Composable
internal fun HomeNews(state: HomeState, callbacks: HomeCallbacks) {
    val count = state.newsCount
    AnchoredMenu(anchor = { open ->
        IconCapsule {
            NewsBell(count, open)
            SettingsGear(callbacks.pages.onSettings, inCapsule = true)
        }
    }, width = NEWS_WIDTH) { close ->
        FoldRow(Unit.takeIf { count == 0 }) { NoNews() }
        val fresh = state.shelf.fresh
        FreshNews(fresh.size, fresh.sumOf { it.newCount }) {
            close()
            callbacks.shelf.onList(ShelfKind.New)
        }
        val names = state.updates.joinToString { it.name }
        UpdateNews(state.updates.size, names) {
            close()
            callbacks.pages.onPlugins()
        }
        CheckNews(state.offers, close, callbacks.onSource)
    }
}

private val BADGE_START = 18.dp
private val BADGE_TOP = 7.dp

@Composable
private fun NewsBell(count: Int, onClick: () -> Unit) = Box {
    val label = pluralStringResource(R.plurals.news_count, count, count)
    PlainIconButton(R.drawable.solar_bell, label, onClick)
    CountBadge(
        count,
        Modifier.align(Alignment.TopCenter)
            .padding(start = BADGE_START, top = BADGE_TOP)
    )
}

@Composable
private fun NoNews() = Text(
    stringResource(R.string.no_news),
    Modifier.padding(Dimens.spaceMd),
    color = MomijiTheme.colors.textSoft,
    style = MomijiTheme.text.note
)

@Composable
private fun FreshNews(novels: Int, chapters: Int, open: () -> Unit) =
    FoldRow((novels to chapters).takeIf { novels > 0 }) { (n, ch) ->
        LinkRow(
            R.drawable.solar_notebook_minimalistic,
            pluralStringResource(R.plurals.news_chapters, ch, ch),
            pluralStringResource(R.plurals.news_saved, n, n),
            open
        )
    }

@Composable
private fun UpdateNews(count: Int, names: String, open: () -> Unit) =
    FoldRow((count to names).takeIf { count > 0 }) { (n, text) ->
        LinkRow(
            R.drawable.solar_restart,
            pluralStringResource(R.plurals.news_updates, n, n),
            text,
            open
        )
    }

@Composable
private fun CheckNews(
    offers: Offers,
    close: () -> Unit,
    onSource: (InstalledPlugin) -> Unit
) = FoldRow(offers.needsCheck.takeIf { it.isNotEmpty() }) { rows ->
    Column {
        for (p in rows) {
            LinkRow(
                R.drawable.solar_danger_circle,
                stringResource(R.string.news_check, p.name),
                stringResource(R.string.news_open_once)
            ) {
                close()
                onSource(p)
            }
        }
    }
}

/**
 * Greet a reader by local time and mention new chapters if any.
 *
 * Update local time when this page resumes.
 *
 * @param state Shelf with unread chapter counts for saved novels.
 */
@Composable
internal fun HomeGreeting(state: HomeState) {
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
    )
}

private val MORNING = 5..11
private val AFTERNOON = 12..17

/**
 * Choose a Home greeting for a local hour.
 *
 * @param hour Local hour from 0 to 23.
 * @return String resource for morning, afternoon, or evening. Hours
 *     outside both daytime ranges use evening.
 */
@StringRes
internal fun greeting(hour: Int) = when (hour) {
    in MORNING -> R.string.good_morning
    in AFTERNOON -> R.string.good_afternoon
    else -> R.string.good_evening
}

private val MARK_ROOM = 48.dp

/**
 * Place refresh feedback beside Home's news and settings controls.
 *
 * @param state News and shelf data for this bar.
 * @param callbacks Actions for opening news destinations and settings.
 * @param pill Refresh status to show, or null to omit its pill.
 */
@Composable
internal fun HomeBar(
    state: HomeState,
    callbacks: HomeCallbacks,
    pill: PillStatus?
) = Row(
    Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically
) {
    StatusPill(
        pill,
        Modifier.weight(1f)
            .padding(start = MARK_ROOM, end = Dimens.spaceSm)
    )
    HomeNews(state, callbacks)
}
