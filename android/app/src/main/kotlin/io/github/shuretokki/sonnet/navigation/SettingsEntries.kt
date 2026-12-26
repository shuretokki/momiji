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
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import coil3.imageLoader
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.appearance.Appearance
import io.github.shuretokki.sonnet.design.Notice
import io.github.shuretokki.sonnet.library.clearHistoryAloud
import io.github.shuretokki.sonnet.reader.ReaderSettingsScreen
import io.github.shuretokki.sonnet.reader.readerSettings
import io.github.shuretokki.sonnet.reader.updateReaderSettings
import io.github.shuretokki.sonnet.runtime.SonnetApplication
import io.github.shuretokki.sonnet.settings.AppearanceScreen
import io.github.shuretokki.sonnet.settings.SettingsCallbacks
import io.github.shuretokki.sonnet.settings.SettingsScreen
import io.github.shuretokki.sonnet.settings.SettingsState
import io.github.shuretokki.sonnet.settings.SettingsTopic
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun EntryProviderScope<NavKey>.settingsEntries(
    stack: NavBackStack<NavKey>,
    appearance: State<Appearance>,
    bottomPadding: State<Dp>,
    onChange: ((Appearance) -> Appearance) -> Unit
) {
    entry<Settings> {
        SettingsList(stack, appearance.value, bottomPadding.value)
    }
    entry<AppearancePage> {
        AppearanceScreen(appearance.value, onChange, {
            val _ = stack.remove(AppearancePage)
        })
    }
    entry<ReaderSettingsPage> {
        val ctx = LocalContext.current
        val scope = rememberCoroutineScope()
        val saved by ctx.readerSettings
            .collectAsStateWithLifecycle(null)
        ReaderSettingsScreen(
            saved ?: return@entry,
            { edit ->
                val _ = scope.launch { ctx.updateReaderSettings(edit) }
            },
            { val _ = stack.remove(ReaderSettingsPage) }
        )
    }
}

@Composable
private fun SettingsList(
    stack: NavBackStack<NavKey>,
    appearance: Appearance,
    bottomPadding: Dp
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
        bottomPadding = bottomPadding
    )
}

/** Gather stored values, or null while they load. */
@Composable
private fun settingsState(
    appearance: Appearance,
    pictures: KeptPictures
): SettingsState? {
    val app = sonnetApp()
    val reader = app.readerSettings
        .collectAsStateWithLifecycle(null).value
    val shelf = app.novels.shelf.collectAsStateWithLifecycle(null).value
    val plugins = installedPlugins()
    val version = rememberVersion()
    if (reader == null || shelf == null || plugins == null) return null
    return SettingsState(
        reader,
        appearance.scheme,
        shelf.checks,
        plugins.installed.size,
        Formatter.formatShortFileSize(app, pictures.bytes),
        version
    )
}

private val SettingsTopic.page
    get() = when (this) {
        SettingsTopic.Reader -> ReaderSettingsPage
        SettingsTopic.Appearance -> AppearancePage
        SettingsTopic.Plugins -> PluginsPage
    }

@Composable
private fun rememberVersion(): String {
    val app = sonnetApp()
    return remember(app) {
        app.packageManager.getPackageInfo(app.packageName, 0)
            .versionName.orEmpty()
    }
}

/** Covers and chapter pictures that this phone keeps. */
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
private fun rememberPictures(): KeptPictures {
    val app = sonnetApp()
    val pictures = remember(app) { KeptPictures(app) }
    LaunchedEffect(pictures) { pictures.measure() }
    return pictures
}
