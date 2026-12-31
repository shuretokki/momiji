package io.github.shuretokki.momiji.navigation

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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import coil3.imageLoader
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.design.News
import io.github.shuretokki.momiji.design.Notice
import io.github.shuretokki.momiji.home.homeCache
import io.github.shuretokki.momiji.home.homeCacheState
import io.github.shuretokki.momiji.home.setHiddenAloud
import io.github.shuretokki.momiji.library.clearHistoryAloud
import io.github.shuretokki.momiji.reader.ComicSettingsScreen
import io.github.shuretokki.momiji.reader.ReaderEdit
import io.github.shuretokki.momiji.reader.ReaderSettings
import io.github.shuretokki.momiji.reader.ReaderSettingsScreen
import io.github.shuretokki.momiji.reader.readerSettings
import io.github.shuretokki.momiji.reader.updateReaderSettings
import io.github.shuretokki.momiji.runtime.MomijiApplication
import io.github.shuretokki.momiji.settings.AboutScreen
import io.github.shuretokki.momiji.settings.AppearanceScreen
import io.github.shuretokki.momiji.settings.BackupSettings
import io.github.shuretokki.momiji.settings.ContentSettings
import io.github.shuretokki.momiji.settings.HiddenNovelAction
import io.github.shuretokki.momiji.settings.HiddenNovelsScreen
import io.github.shuretokki.momiji.settings.HiddenNovelsState
import io.github.shuretokki.momiji.settings.SettingsCallbacks
import io.github.shuretokki.momiji.settings.SettingsScreen
import io.github.shuretokki.momiji.settings.SettingsState
import io.github.shuretokki.momiji.settings.SettingsTopic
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
    entry<AboutPage> {
        val version = rememberVersion()
        AboutScreen({ CheckForUpdates(version) }, aboutLinks()) {
            val _ = stack.remove(AboutPage)
        }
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

@Serializable
private data object AboutPage : NavKey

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
    val app = momijiApp()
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
                            R.drawable.solar_check
                        )
                    )
                }
            },
            libraryTransfer = {
                BackupSettings(
                    app.novels,
                    app.pluginLibrary,
                    app.notices
                )
            }
        ),
        onBack = { val _ = stack.remove(Settings) }
    )
}

@Composable
private fun rememberPictures(): KeptPictures {
    val app = momijiApp()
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
    val app = momijiApp()
    val reader = app.readerSettings
        .collectAsStateWithLifecycle(null).value
    val shelf = app.novels.shelf.collectAsStateWithLifecycle(null).value
    val flow = remember(app) { app.homeCache.homeCacheState }
    val cache = flow.collectAsStateWithLifecycle(null).value
    val plugins = installedPlugins()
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
            version = rememberVersion()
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
        SettingsTopic.About -> AboutPage
    }

@Composable
private fun aboutLinks(): (String) -> Unit {
    val browser = LocalUriHandler.current
    val notices = momijiApp().notices
    val error = Notice(
        R.string.about_link_failed,
        R.drawable.solar_danger_circle,
        News.Failed
    )
    return { url ->
        try {
            browser.openUri(url)
        } catch (_: IllegalArgumentException) {
            notices.show(error)
        } catch (_: SecurityException) {
            notices.show(error)
        }
    }
}

@Composable
private fun rememberVersion(): String {
    val app = momijiApp()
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
    private val app: MomijiApplication,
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
    val app = momijiApp()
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
