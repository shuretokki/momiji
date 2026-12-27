package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.browse.AuthorNovels
import io.github.shuretokki.sonnet.browse.BrowseCallbacks
import io.github.shuretokki.sonnet.browse.BrowseScreen
import io.github.shuretokki.sonnet.browse.CheckControls
import io.github.shuretokki.sonnet.browse.LastCheck
import io.github.shuretokki.sonnet.browse.PluginPreferences
import io.github.shuretokki.sonnet.browse.PluginsScreen
import io.github.shuretokki.sonnet.browse.PluginsViewModel
import io.github.shuretokki.sonnet.browse.SourceCallbacks
import io.github.shuretokki.sonnet.browse.SourceQuery
import io.github.shuretokki.sonnet.browse.SourceScreen
import io.github.shuretokki.sonnet.browse.SourceViewModel
import io.github.shuretokki.sonnet.browse.links
import io.github.shuretokki.sonnet.browse.plainPopular
import io.github.shuretokki.sonnet.design.FoldRow
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.TabFrame
import io.github.shuretokki.sonnet.library.page
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.pluginStore
import io.github.shuretokki.sonnet.routes.SourcePage
import io.github.shuretokki.sonnet.routes.page
import io.github.shuretokki.sonnet.runtime.SonnetApplication

/**
 * Register Browse and plugin management with links to source pages.
 *
 * @param stack Back stack for opening sources and leaving management.
 * @param frame Live tab layout for Browse, including bottom padding.
 */
internal fun EntryProviderScope<NavKey>.pluginEntries(
    stack: NavBackStack<NavKey>,
    frame: State<TabFrame>
) {
    entry<Browse> {
        BrowseScreen(
            installedPlugins() ?: return@entry,
            BrowseCallbacks(
                onOpen = { plugin -> stack.open(plugin.page()) },
                onSettings = { stack.open(Settings) },
                onPlugins = { stack.open(PluginsPage) }
            ),
            frame = frame.value
        )
    }
    entry<PluginsPage> {
        val app = sonnetApp()
        val model = viewModel {
            PluginsViewModel(
                app.pluginLibrary,
                app.pluginStore.data,
                app.pluginHealth,
                PluginPreferences(app.sources, app.pluginLibrary),
                app.notices
            )
        }
        val state by model.state.collectAsStateWithLifecycle()
        PluginsScreen(
            state,
            model,
            { val _ = stack.remove(PluginsPage) },
            { plugin -> stack.open(plugin.page()) }
        )
    }
}

/**
 * Register source catalogs and full novel pages in one provider.
 *
 * @param stack Back stack for source links, novel pages, and Back.
 */
internal fun EntryProviderScope<NavKey>.novelEntries(
    stack: NavBackStack<NavKey>
) {
    sourceEntry(stack)
    novelEntry(stack)
}

private fun EntryProviderScope<NavKey>.sourceEntry(
    stack: NavBackStack<NavKey>
) = entry<SourcePage>(
    metadata = { mapOf(ROUTE_KEY to it) }
) { route ->
    val app = sonnetApp()
    val model = viewModel { sourceModel(app, route) }
    val state by model.state.collectAsStateWithLifecycle()
    WithQuickLook(stack) { peek ->
        WithSourceIcon(installedPlugins()?.find(route.source)) {
            SourceScreen(
                state,
                model,
                SourceCallbacks(
                    onBack = { val _ = stack.remove(route) },
                    onOpen = { stack.open(it.page(route.source)) },
                    onPeek = { peek(it.page(route.source)) },
                    recovery = { SourceRecovery(app, route.source) }
                )
            )
        }
    }
}

private fun sourceModel(
    app: SonnetApplication,
    route: SourcePage
): SourceViewModel {
    val key = route.source
    val src = app.gateway(key)
    val author = route.author.takeIf(String::isNotEmpty)
        ?.let(::AuthorNovels)
    return SourceViewModel(
        route.name,
        src,
        fetch = { q, page ->
            val fetch = suspend {
                src.use {
                    author?.links(it, page) ?: it.links(q, page)
                }
            }
            if (page == 1 && q.plainPopular) {
                app.pluginHealth.observeLoad(
                    key,
                    HealthStep.Popular,
                    fetch
                ) { links ->
                    if (links.isEmpty()) {
                        HealthOutcome.Broken
                    } else {
                        HealthOutcome.Working
                    }
                }
            } else {
                fetch()
            }
        },
        first = SourceQuery(term = route.term, author = route.author)
    )
}

@Composable
private fun SourceRecovery(
    app: SonnetApplication,
    key: SourceKey,
    model: PluginsViewModel = viewModel {
        PluginsViewModel(
            app.pluginLibrary,
            app.pluginStore.data,
            app.pluginHealth,
            PluginPreferences(app.sources, app.pluginLibrary),
            app.notices,
            key.listUrl
        )
    }
) {
    val state by model.state.collectAsStateWithLifecycle()
    val row = state.installed.find {
        it.plugin.id == key.id && it.plugin.listUrl == key.listUrl
    } ?: return
    LastCheck(row.plugin.health)
    CheckControls(
        state.status,
        R.string.health_check,
        { model.check(listOf(row.plugin)) },
        model::cancelCheck
    )
    FoldRow(row.latest.takeIf { row.hasUpdate }) { entry ->
        SonnetButton(
            stringResource(R.string.update),
            { model.update(entry) }
        )
    }
}
