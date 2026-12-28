package io.github.shuretokki.sonnet.navigation

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import coil3.imageLoader
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.appearance.Appearance
import io.github.shuretokki.sonnet.design.Notice
import io.github.shuretokki.sonnet.home.homeCache
import io.github.shuretokki.sonnet.home.homeCacheState
import io.github.shuretokki.sonnet.home.setHiddenAloud
import io.github.shuretokki.sonnet.library.clearHistoryAloud
import io.github.shuretokki.sonnet.reader.ComicSettingsScreen
import io.github.shuretokki.sonnet.reader.ReaderEdit
import io.github.shuretokki.sonnet.reader.ReaderSettings
import io.github.shuretokki.sonnet.reader.ReaderSettingsScreen
import io.github.shuretokki.sonnet.reader.readerSettings
import io.github.shuretokki.sonnet.reader.updateReaderSettings
import io.github.shuretokki.sonnet.runtime.SonnetApplication
import io.github.shuretokki.sonnet.settings.AppearanceScreen
import io.github.shuretokki.sonnet.settings.ContentSettings
import io.github.shuretokki.sonnet.settings.HiddenNovelAction
import io.github.shuretokki.sonnet.settings.HiddenNovelsScreen
import io.github.shuretokki.sonnet.settings.HiddenNovelsState
import io.github.shuretokki.sonnet.settings.SettingsCallbacks
import io.github.shuretokki.sonnet.settings.SettingsScreen
import io.github.shuretokki.sonnet.settings.SettingsState
import io.github.shuretokki.sonnet.settings.SettingsTopic
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/**
 * Register settings pages for appearance, hidden novels, and reading.
 *
 * @param stack Back stack for links and dismissal in Settings.
 * @param appearance Live appearance options to show.
 * @param onChange Action that saves an edit to appearance options.
 */
internal fun EntryProviderScope<NavKey>.settingsEntries(
    stack: NavBackStack<NavKey>,
    appearance: State<Appearance>,
    onChange: ((Appearance) -> Appearance) -> Unit
) {
    entry<Settings> {
        SettingsList(stack, appearance.value)
    }
    entry<AppearancePage> {
        AppearanceScreen(appearance.value, onChange, {
            val _ = stack.remove(AppearancePage)
        })
    }
    entry<HiddenNovelsPage> {
        HiddenNovelsEntry { val _ = stack.remove(HiddenNovelsPage) }
    }
    entry<ReaderSettingsPage> {
        ReaderSettingsEntry { saved, edit ->
            ReaderSettingsScreen(saved, edit) {
                val _ = stack.remove(ReaderSettingsPage)
            }
        }
    }
    entry<ComicSettingsPage> {
        ReaderSettingsEntry { saved, edit ->
            ComicSettingsScreen(saved, edit) {
                val _ = stack.remove(ComicSettingsPage)
            }
        }
    }
}

@Serializable
private data object ComicSettingsPage : NavKey

/**
 * Select a settings destination for an open chapter.
 *
 * @param isComic Whether this chapter displays comic pictures.
 * @return Route to comic settings for comics or reader settings for
 *     other chapters.
 */
internal fun readingSettingsPage(isComic: Boolean): NavKey =
    if (isComic) ComicSettingsPage else ReaderSettingsPage

@Composable
private fun ReaderSettingsEntry(
    content: @Composable (ReaderSettings, ReaderEdit) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved by ctx.readerSettings.collectAsStateWithLifecycle(null)
    content(saved ?: return) { edit ->
        val _ = scope.launch { ctx.updateReaderSettings(edit) }
    }
}

@Serializable
private data object HiddenNovelsPage : NavKey

@Composable
private fun SettingsList(
    stack: NavBackStack<NavKey>,
    appearance: Appearance
) {
    val app = sonnetApp()
    val scope = rememberCoroutineScope()
    val pictures = rememberPictures()
    SettingsScreen(
        settingsState(appearance, pictures) ?: return,
        SettingsCallbacks(
            onOpen = { stack.open(it.page) },
            onChecks = {
                val _ = scope.launch { app.novels.checkEvery(it) }
            },
            onClearHistory = {
                val _ =
                    scope.launch {
                        app.novels.clearHistoryAloud(app.notices)
                    }
            },
            onClearPictures = {
                val _ = scope.launch {
                    pictures.clear()
                    app.notices.show(
                        Notice(
                            R.string.pictures_cleared,
                            R.drawable.ph_check
                        )
                    )
                }
            }
        ),
        onBack = { val _ = stack.remove(Settings) }
    )
}

@Composable
private fun rememberPictures(): KeptPictures {
    val app = sonnetApp()
    val pictures = remember(app) { KeptPictures(app) }
    LaunchedEffect(pictures) { pictures.measure() }
    return pictures
}

/**
 * Gather stored values for a settings screen and its summary rows.
 *
 * @param appearance Live appearance options with a color scheme.
 * @param pictures Tracks disk space used by cached pictures.
 * @return Settings and counts, or null until reader settings, shelf,
 *     Home cache, and installed plugins have loaded.
 */
@Composable
private fun settingsState(
    appearance: Appearance,
    pictures: KeptPictures
): SettingsState? {
    val app = sonnetApp()
    val reader = app.readerSettings
        .collectAsStateWithLifecycle(null).value
    val shelf = app.novels.shelf.collectAsStateWithLifecycle(null).value
    val flow = remember(app) { app.homeCache.homeCacheState }
    val cache = flow.collectAsStateWithLifecycle(null).value
    val plugins = installedPlugins()
    val version = rememberVersion()
    if (reader == null || shelf == null || plugins == null) return null
    return cache?.let {
        SettingsState(
            reader,
            appearance.scheme,
            ContentSettings(
                shelf.checks,
                it.hidden.size,
                Formatter.formatShortFileSize(app, pictures.bytes)
            ),
            plugins.installed.size,
            version
        )
    }
}

private val SettingsTopic.page
    get() = when (this) {
        SettingsTopic.Reader -> ReaderSettingsPage
        SettingsTopic.Comics -> ComicSettingsPage
        SettingsTopic.Appearance -> AppearancePage
        SettingsTopic.Plugins -> PluginsPage
        SettingsTopic.HiddenNovels -> HiddenNovelsPage
    }

@Composable
private fun rememberVersion(): String {
    val app = sonnetApp()
    return remember(app) {
        app.packageManager.getPackageInfo(app.packageName, 0)
            .versionName.orEmpty()
    }
}

/**
 * Track disk space used by cached covers and chapter pictures.
 *
 * Clearing pictures empties both memory and disk caches and updates
 * this disk space count.
 *
 * @param app Application that owns these image caches.
 * @param io Dispatcher for disk cache operations.
 */
private class KeptPictures(
    private val app: SonnetApplication,
    private val io: CoroutineDispatcher = Dispatchers.IO
) {
    var bytes by mutableLongStateOf(0L)
        private set

    suspend fun measure() {
        bytes = withContext(io) {
            app.imageLoader.diskCache?.size ?: 0L
        }
    }

    suspend fun clear() {
        app.imageLoader.memoryCache?.clear()
        withContext(io) {
            app.imageLoader.diskCache?.clear()
        }
        measure()
    }
}

@Composable
private fun HiddenNovelsEntry(onBack: () -> Unit) {
    val app = sonnetApp()
    val scope = rememberCoroutineScope()
    val store = app.homeCache
    val flow = remember(store) { store.homeCacheState }
    val cache by flow.collectAsStateWithLifecycle(null)
    val hidden = cache?.hidden ?: return
    val state = remember(hidden, app, scope) {
        val rows = hidden.map { n ->
            HiddenNovelAction(n.key, n.name, n.sourceName) {
                val _ = scope.launch {
                    store.setHiddenAloud(n, app.notices, hide = false)
                }
            }
        }
        HiddenNovelsState(rows)
    }
    HiddenNovelsScreen(state, onBack)
}
