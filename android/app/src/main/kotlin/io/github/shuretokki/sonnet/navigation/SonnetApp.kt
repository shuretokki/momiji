package io.github.shuretokki.sonnet.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.shuretokki.sonnet.HomeScreen
import io.github.shuretokki.sonnet.LibraryScreen
import io.github.shuretokki.sonnet.SettingsScreen
import io.github.shuretokki.sonnet.appearance.Appearance
import io.github.shuretokki.sonnet.appearance.AppearanceScreen
import io.github.shuretokki.sonnet.appearance.appearanceStore
import io.github.shuretokki.sonnet.design.SonnetTheme
import kotlinx.coroutines.launch

private val tabs = setOf<NavKey>(Home, Browse, Library, Settings)

@Composable
fun SonnetApp(modifier: Modifier = Modifier) {
    val store = LocalContext.current.appearanceStore
    val saved by store.data.collectAsStateWithLifecycle(null)
    val appearance = saved ?: return
    val scope = rememberCoroutineScope()
    SonnetTheme(appearance) {
        AppShell(appearance, modifier = modifier) { edit ->
            val _ = scope.launch {
                val _ = store.updateData { edit(it) }
            }
        }
    }
}

@Composable
private fun AppShell(
    appearance: Appearance,
    modifier: Modifier = Modifier,
    onChange: ((Appearance) -> Appearance) -> Unit
) {
    val stack = rememberNavBackStack(Home)
    val prefs = rememberUpdatedState(appearance)
    Scaffold(
        modifier.fillMaxSize().background(SonnetTheme.colors.pageFill),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (stack.last() in tabs) {
                SonnetNavigationBar(
                    stack.last(),
                    appearance.navigation,
                    stack::selectTab
                )
            }
        }
    ) { pad ->
        val space = rememberUpdatedState(pad.calculateBottomPadding())
        NavDisplay(
            stack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            entryProvider = stack.screenEntries(prefs, space, onChange)
        )
    }
}

private fun NavBackStack<NavKey>.screenEntries(
    appearance: State<Appearance>,
    bottomPadding: State<Dp>,
    onChange: ((Appearance) -> Appearance) -> Unit
): (NavKey) -> NavEntry<NavKey> = entryProvider {
    entry<Home> { HomeScreen(bottomPadding = bottomPadding.value) }
    pluginEntries(this@screenEntries, bottomPadding)
    novelEntries(this@screenEntries)
    readerEntry(this@screenEntries)
    entry<Library> {
        LibraryScreen(
            onBrowse = { selectTab(Browse) },
            bottomPadding = bottomPadding.value
        )
    }
    entry<Settings> {
        SettingsScreen(
            appearance.value.mode,
            onAppearance = { open(AppearancePage) },
            bottomPadding = bottomPadding.value
        )
    }
    entry<AppearancePage> {
        AppearanceScreen(appearance.value, onChange, {
            val _ = remove(AppearancePage)
        })
    }
}

internal fun NavBackStack<NavKey>.open(page: NavKey) {
    if (last() != page) {
        val _ = add(page)
    }
}

private fun NavBackStack<NavKey>.selectTab(tab: NavKey) {
    if (last() == tab) return
    subList(1, size).clear()
    if (tab != Home) {
        val _ = add(tab)
    }
}
