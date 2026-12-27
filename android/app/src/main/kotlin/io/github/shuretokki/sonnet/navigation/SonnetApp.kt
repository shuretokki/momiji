package io.github.shuretokki.sonnet.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import io.github.shuretokki.sonnet.appearance.Appearance
import io.github.shuretokki.sonnet.appearance.StartPage
import io.github.shuretokki.sonnet.appearance.appearanceStore
import io.github.shuretokki.sonnet.design.LocalNoticeBar
import io.github.shuretokki.sonnet.design.NoticeBar
import io.github.shuretokki.sonnet.design.NoticeHost
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.pageSlide
import kotlinx.coroutines.launch

private val tabs = setOf<NavKey>(Home, Browse, Library, Settings)
private val tabContentKeys =
    tabs.map { NavEntry(it) { }.contentKey }.toSet()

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
    val stack = rememberStack(appearance.start)
    val notices = sonnetApp().notices
    val prefs = rememberUpdatedState(appearance)
    val bar = remember { BarMotion() }
    // a page change must not stop an undo that already began.
    val scope = rememberCoroutineScope()
    val capsule = remember(stack, scope) {
        NoticeBar(scope, stack::open)
    }
    CompositionLocalProvider(LocalNoticeBar provides capsule) {
        Scaffold(
            modifier.fillMaxSize().background(SonnetTheme.colors.page),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { NoticeHost(notices) },
            bottomBar = {
                SonnetNavigationBar(
                    stack.last { it in tabs },
                    appearance.navigation,
                    stack::selectTab,
                    Modifier.graphicsLayer {
                        translationY = (1f - bar.shown()) * size.height
                    }.focusProperties {
                        canFocus = stack.last() in tabs
                    }
                )
            }
        ) { pad ->
            val space =
                rememberUpdatedState(pad.calculateBottomPadding())
            val pages = stack.screenEntries(prefs, space, onChange)
            CoverTransitions(stack.last()) {
                AppDisplay(stack, bar, pages)
            }
        }
    }
}

/** Open a chosen page first, with Home behind it. */
@Composable
private fun rememberStack(start: StartPage): NavBackStack<NavKey> {
    val first = rememberSaveable { start }
    return when (first) {
        StartPage.Home -> rememberNavBackStack(Home)
        StartPage.Browse -> rememberNavBackStack(Home, Browse)
        StartPage.Library -> rememberNavBackStack(Home, Library)
    }
}

@Composable
private fun AppDisplay(
    stack: NavBackStack<NavKey>,
    bar: BarMotion,
    entries: (NavKey) -> NavEntry<NavKey>
) {
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val endSign = if (ltr) 1 else -1
    bar.recordTopPage(stack.last())
    NavDisplay(
        stack,
        // keep black behind pages. A lighter fill can brighten pages.
        modifier = Modifier.fillMaxSize().clipToBounds()
            .background(Color.Black),
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        transitionSpec = { pageMotion(endSign, isPop = false) },
        popTransitionSpec = { pageMotion(endSign, isPop = true) },
        entryProvider = { key ->
            val entry = entries(key)
            val isTab = entry.contentKey in tabContentKeys
            NavEntry(navEntry = entry) {
                PageContent(bar, isTab, key == bar.novelUnderlay) {
                    entry.Content()
                }
            }
        }
    )
    // call after NavDisplay. A swipe back then plays the same motion as
    // a back button, without a preview under a finger.
    BackHandler(stack.size > 1) { val _ = stack.removeLastOrNull() }
}

private fun AnimatedContentTransitionScope<Scene<NavKey>>.pageMotion(
    endSign: Int,
    isPop: Boolean
): ContentTransform {
    val from = initialState.entries.last()
    val to = targetState.entries.last()
    val isTab = from.contentKey in tabContentKeys
    return when {
        isFadeMotion(from.route, to.route, isPop) ->
            routeFade(isPop)

        isTab && to.contentKey in tabContentKeys ->
            EnterTransition.None togetherWith ExitTransition.None

        else -> pageSlide(endSign, isPop)
    }
}

private fun NavBackStack<NavKey>.screenEntries(
    appearance: State<Appearance>,
    bottomPadding: State<Dp>,
    onChange: ((Appearance) -> Appearance) -> Unit
): (NavKey) -> NavEntry<NavKey> = entryProvider {
    shelfEntries(this@screenEntries, bottomPadding) {
        selectTab(Browse)
    }
    pluginEntries(this@screenEntries, bottomPadding)
    novelEntries(this@screenEntries)
    readerEntry(this@screenEntries)
    settingsEntries(
        this@screenEntries,
        appearance,
        bottomPadding,
        onChange
    )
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
