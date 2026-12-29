package io.github.shuretokki.momiji.home

import io.github.shuretokki.momiji.appearance.HomeTop
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.source.FirstStep

/**
 * Supply one snapshot for Home shelves and news.
 *
 * @property shelf Saved novels and reading history.
 * @property suggestions Ranked picks and popular rows to show.
 * @property today Local date in days since January 1, 1970.
 * @property step Setup action, or null if a plugin is installed.
 * @property offers What sources answered so far.
 * @property updates Plugins with a newer version in their list.
 * @property top Layout for a latest title.
 */
internal data class HomeState(
    val shelf: NovelShelf,
    val suggestions: Suggestions,
    val today: Long,
    val step: FirstStep?,
    val offers: Offers,
    val updates: List<InstalledPlugin>,
    val top: HomeTop = HomeTop.Cover
) {
    val newsCount get() =
        shelf.fresh.size + updates.size + offers.needsCheck.size
}
