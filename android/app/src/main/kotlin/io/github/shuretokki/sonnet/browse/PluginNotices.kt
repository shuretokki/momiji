package io.github.shuretokki.sonnet.browse

import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.News
import io.github.shuretokki.sonnet.design.Notice
import io.github.shuretokki.sonnet.design.NoticeAction
import io.github.shuretokki.sonnet.design.undo
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.PluginUpdate
import io.github.shuretokki.sonnet.routes.page

/**
 * Announce a new plugin and offer to open its source page.
 *
 * @return Success notice with a Browse action.
 */
internal fun InstalledPlugin.installedNotice() = Notice(
    R.string.plugin_installed,
    R.drawable.ph_puzzle_piece,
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
    R.drawable.ph_check,
    name = plugin.name
)

/**
 * Tell a person when undoing a plugin removal fails.
 *
 * @return Failure notice naming this plugin.
 */
internal fun InstalledPlugin.restoreFailedNotice() = Notice(
    R.string.plugin_restore_failed,
    R.drawable.ph_warning_circle,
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
    R.drawable.ph_trash,
    News.Removed,
    name,
    undo(back)
)
