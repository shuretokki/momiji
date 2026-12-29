package io.github.shuretokki.momiji.navigation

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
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
import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.appearance.NavigationStyle
import io.github.shuretokki.momiji.appearance.StartPage
import io.github.shuretokki.momiji.appearance.appearanceStore
import io.github.shuretokki.momiji.design.LocalNoticeBar
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.NoticeBar
import io.github.shuretokki.momiji.design.NoticeHost
import io.github.shuretokki.momiji.design.TabFrame
import io.github.shuretokki.momiji.design.pageSlide
import io.github.shuretokki.momiji.library.hasBothKinds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Start Momiji's navigation after saved appearance options load.
 *
 * @param modifier Layout for this app's outer scaffold.
 */
@Composable
fun MomijiApp(modifier: Modifier = Modifier) {
    val store = LocalContext.current.appearanceStore
    val saved by store.data.collectAsStateWithLifecycle(null)
    val appearance = saved ?: return
    val scope = rememberCoroutineScope()
    val shelf = momijiApp().novels.shelf
    val mixed by remember(shelf) {
        shelf.map { it.hasBothKinds }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(false)
    MomijiTheme(appearance, labelFormats = mixed) {
        AppShell(
            appearance,
            onChange = { edit ->
                val _ = scope.launch {
                    val _ = store.updateData(edit)
                }
            },
            modifier = modifier
        )
    }
}

@Composable
private fun AppShell(
    appearance: Appearance,
    onChange: ((Appearance) -> Appearance) -> Unit,
    modifier: Modifier = Modifier
) {
    val stack = rememberStack(appearance.start)
    // a page change must not stop an undo that already began.
    val scope = rememberCoroutineScope()
    val capsule = remember(stack, scope) {
        NoticeBar(scope, stack::open)
    }
    CompositionLocalProvider(LocalNoticeBar provides capsule) {
        AppScaffold(stack, appearance, scope, onChange, modifier)
    }
}

@Composable
private fun AppScaffold(
    stack: NavBackStack<NavKey>,
    appearance: Appearance,
    scope: CoroutineScope,
    onChange: ((Appearance) -> Appearance) -> Unit,
    modifier: Modifier = Modifier
) {
    val bar = remember { BarMotion() }
    var homeCardVisible by remember { mutableStateOf(false) }
    val emit = remember { { seen: Boolean -> homeCardVisible = seen } }
    val taps = remember {
        MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    }
    val onContinueCardVisible = emit.takeIf {
        appearance.navigation.hasContinue
    }
    Scaffold(
        modifier.fillMaxSize().background(MomijiTheme.colors.page),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { NoticeHost(momijiApp().notices) },
        bottomBar = {
            TabNavigation(
                stack,
                appearance.navigation,
                bar,
                homeCardVisible
            ) { stack.tapTab(it, taps) }
        }
    ) { pad ->
        val space = pad.calculateBottomPadding()
        val frame = rememberUpdatedState(
            remember(space, taps) { TabFrame(space, taps) }
        )
        val pages = stack.screenEntries(
            rememberUpdatedState(appearance),
            frame,
            scope,
            onChange,
            onContinueCardVisible
        )
        CoverTransitions(stack.last()) {
            AppDisplay(stack, bar, pages)
        }
    }
}

/**
 * Start with Home at a stack's base and open any preferred tab above.
 *
 * @param start Start page preference used on initial composition.
 * @return Restorable stack with Home at its base.
 */
@Composable
private fun rememberStack(start: StartPage): NavBackStack<NavKey> {
    val first = rememberSaveable { start }
    return when (first) {
        StartPage.Home -> rememberNavBackStack(Home)
        StartPage.Browse -> rememberNavBackStack(Home, Browse)
        StartPage.Library -> rememberNavBackStack(Home, Library)
    }
}

private val tabs = setOf<NavKey>(Home, Browse, Library, Search)
private val tabContentKeys =
    tabs.map { NavEntry(it) { }.contentKey }.toSet()

@Composable
private fun TabNavigation(
    stack: NavBackStack<NavKey>,
    style: NavigationStyle,
    bar: BarMotion,
    homeCardVisible: Boolean,
    onSelect: (NavKey) -> Unit
) {
    val selected = stack.last { it in tabs }
    val reading = if (style.hasContinue) {
        val shelf by momijiApp().novels.shelf
            .collectAsStateWithLifecycle(null)
        ContinueReading(
            titles = remember(shelf) {
                shelf?.continueTitles().orEmpty()
            },
            homeCardVisible = homeCardVisible,
            onRead = stack::resumeReading
        )
    } else {
        null
    }
    MomijiNavigationBar(
        selected,
        style,
        onSelect,
        Modifier.graphicsLayer {
            val gone = size.height + DOCK_FADE_RISE.toPx()
            translationY = (1f - bar.shown()) * gone
        }.focusProperties { canFocus = stack.last() in tabs },
        reading
    )
}

private fun NavBackStack<NavKey>.screenEntries(
    appearance: State<Appearance>,
    frame: State<TabFrame>,
    scope: CoroutineScope,
    onChange: ((Appearance) -> Appearance) -> Unit,
    onContinueCardVisible: ((Boolean) -> Unit)?
): (NavKey) -> NavEntry<NavKey> = entryProvider {
    homeEntry(
        this@screenEntries,
        frame,
        appearance,
        onContinueCardVisible
    )
    libraryEntries(this@screenEntries, frame) {
        selectTab(Browse)
    }
    pluginEntries(this@screenEntries, frame)
    searchEntry(this@screenEntries, frame, scope)
    novelEntries(this@screenEntries)
    readerEntry(this@screenEntries)
    settingsEntries(
        this@screenEntries,
        appearance,
        onChange
    )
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
    BackHandler(stack.size > 1 && stack.last() != Search) {
        val _ = stack.removeLastOrNull()
    }
}

private fun AnimatedContentTransitionScope<Scene<NavKey>>.pageMotion(
    endSign: Int,
    isPop: Boolean
): ContentTransform {
    val from = initialState.entries.last()
    val to = targetState.entries.last()
    val isTab = from.contentKey in tabContentKeys
    val lower = if (isPop) to.route else from.route
    val upper = if (isPop) from.route else to.route
    return when {
        isFadeMotion(from.route, to.route, isPop) ->
            routeFade(isPop, isFeaturedHomeMotion(lower, upper))

        isTab && to.contentKey in tabContentKeys ->
            EnterTransition.None togetherWith ExitTransition.None

        else -> pageSlide(endSign, isPop)
    }
}

/**
 * Push a route unless this stack already has that route on top.
 *
 * @param page Route to open above this stack's current page.
 */
internal fun NavBackStack<NavKey>.open(page: NavKey) {
    if (last() != page) {
        val _ = add(page)
    }
}

private fun NavBackStack<NavKey>.tapTab(
    tab: NavKey,
    again: MutableSharedFlow<Unit>
) {
    if (last() == tab) {
        val _ = again.tryEmit(Unit)
    } else {
        selectTab(tab)
    }
}

private fun NavBackStack<NavKey>.selectTab(tab: NavKey) {
    if (last() == tab) return
    subList(1, size).clear()
    if (tab != Home) {
        val _ = add(tab)
    }
}
