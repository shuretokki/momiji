package io.github.shuretokki.momiji.browse

import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.News
import io.github.shuretokki.momiji.design.Notice
import io.github.shuretokki.momiji.design.NoticeAction
import io.github.shuretokki.momiji.design.undo
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.PluginUpdate
import io.github.shuretokki.momiji.routes.page

/**
 * Announce a new plugin and offer to open its source page.
 *
 * @return Success notice with a Browse action.
 */
internal fun InstalledPlugin.installedNotice() = Notice(
    R.string.plugin_installed,
    R.drawable.solar_puzzle,
    name = name,
    action = NoticeAction(R.string.browse, page())
)

/**
 * Tell a person whether an update changed their installed plugin.
 *
 * @return Notice naming this plugin and its update status.
 */
internal fun PluginUpdate.notice() = Notice(
    if (changed) R.string.plugin_updated else R.string.plugin_current,
    R.drawable.solar_check,
    name = plugin.name
)

/**
 * Tell a person when undoing a plugin removal fails.
 *
 * @return Failure notice naming this plugin.
 */
internal fun InstalledPlugin.restoreFailedNotice() = Notice(
    R.string.plugin_restore_failed,
    R.drawable.solar_danger_circle,
    News.Failed,
    name
)

/**
 * Announce a removal and offer to restore this plugin.
 *
 * @param back Restore action to run if a person chooses Undo.
 * @return Removal notice with an Undo action.
 */
internal fun InstalledPlugin.uninstalledNotice(
    back: suspend () -> Unit
) = Notice(
    R.string.plugin_uninstalled,
    R.drawable.solar_trash_bin_minimalistic,
    News.Removed,
    name,
    undo(back)
)
