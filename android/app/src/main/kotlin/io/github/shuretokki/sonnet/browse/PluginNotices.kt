package io.github.shuretokki.sonnet.browse

import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.News
import io.github.shuretokki.sonnet.design.Notice
import io.github.shuretokki.sonnet.design.NoticeAction
import io.github.shuretokki.sonnet.design.undo
import io.github.shuretokki.sonnet.navigation.page
import io.github.shuretokki.sonnet.plugin.InstalledPlugin

internal fun InstalledPlugin.installedNotice() = Notice(
    R.string.plugin_installed,
    R.drawable.ph_puzzle_piece,
    name = name,
    action = NoticeAction(R.string.browse, page())
)

internal fun InstalledPlugin.updatedNotice() = Notice(
    R.string.plugin_updated,
    R.drawable.ph_check,
    name = name
)

internal fun InstalledPlugin.uninstalledNotice(
    back: suspend () -> Unit
) = Notice(
    R.string.plugin_uninstalled,
    R.drawable.ph_trash,
    News.Removed,
    name,
    undo(back)
)
