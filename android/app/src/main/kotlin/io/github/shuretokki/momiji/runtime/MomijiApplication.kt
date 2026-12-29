package io.github.shuretokki.momiji.runtime

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.os.SystemClock
import coil3.EventListener
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.imageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.browse.health.HealthProbe
import io.github.shuretokki.momiji.browse.health.PluginHealth
import io.github.shuretokki.momiji.design.News
import io.github.shuretokki.momiji.design.Notice
import io.github.shuretokki.momiji.design.Notices
import io.github.shuretokki.momiji.library.CoverColorWorker
import io.github.shuretokki.momiji.library.NovelLibrary
import io.github.shuretokki.momiji.library.SHELF_FILE
import io.github.shuretokki.momiji.library.coverColorStore
import io.github.shuretokki.momiji.library.novelStore
import io.github.shuretokki.momiji.plugin.HostCheck
import io.github.shuretokki.momiji.plugin.HostRules
import io.github.shuretokki.momiji.plugin.InstalledSource
import io.github.shuretokki.momiji.plugin.PLUGIN_LIMIT_BYTES
import io.github.shuretokki.momiji.plugin.PageLoader
import io.github.shuretokki.momiji.plugin.PluginLibrary
import io.github.shuretokki.momiji.plugin.PluginUpdates
import io.github.shuretokki.momiji.plugin.SourceGateway
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.SourcePicture
import io.github.shuretokki.momiji.plugin.SourcePictureLoader
import io.github.shuretokki.momiji.plugin.Sources
import io.github.shuretokki.momiji.plugin.pluginStore
import io.github.shuretokki.momiji.plugin.publicNetwork
import io.github.shuretokki.momiji.storage.RecoveryListener
import io.github.shuretokki.momiji.update.AppUpdates
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttp
import okhttp3.OkHttpClient
import okhttp3.Request

class MomijiApplication :
    Application(),
    SingletonImageLoader.Factory,
    RecoveryListener {
    private val http by lazy {
        OkHttpClient.Builder().publicNetwork().build()
    }
    private val browserAgent by lazy { browserName() }
    val pageLoader by lazy { PageLoader({ browserAgent }) }
    val pluginLibrary by lazy {
        val dir = filesDir.resolve("plugins")
        PluginLibrary(::download, dir, pluginStore)
    }
    val sources by lazy { Sources(this, pageLoader, pluginLibrary) }
    internal val notices = Notices()
    internal val appUpdates by lazy {
        if (packageName == "io.github.shuretokki.momiji") {
            AppUpdates(this, http, notices)
        } else {
            null
        }
    }
    internal val novels by lazy {
        NovelLibrary(novelStore, colorStore = coverColorStore())
    }
    private val coverColorWorker by lazy {
        CoverColorWorker(this, novels)
    }
    internal val pluginHealth by lazy {
        PluginHealth(pluginStore, ::isConnected) { key, run ->
            HealthProbe(sources, key, run, ::decodesCover).start()
        }
    }
    internal val pluginUpdates by lazy {
        PluginUpdates(
            pluginLibrary,
            pluginStore.data,
            SystemClock::elapsedRealtime
        )
    }

    override fun onCreate() {
        super.onCreate()
        // some phones skip the startup provider that OkHttp relies on.
        OkHttp.initialize(this)
        val _ = CoroutineScope(SupervisorJob()).launch {
            coverColorWorker.watch(imageLoader)
        }
    }

    override fun onRecovered(fileName: String, restored: Boolean) {
        val shelf = fileName == SHELF_FILE
        val text = when {
            shelf && restored -> R.string.shelf_restored
            shelf -> R.string.shelf_reset
            restored -> R.string.plugins_restored
            else -> R.string.plugins_reset
        }
        notices.show(
            Notice(text, R.drawable.solar_danger_circle, News.Failed)
        )
    }

    private fun isConnected(): Boolean {
        val net = getSystemService(ConnectivityManager::class.java)
        return net?.activeNetwork != null
    }

    private suspend fun decodesCover(picture: SourcePicture): Boolean {
        val req = ImageRequest.Builder(this).data(picture)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.DISABLED).build()
        return imageLoader.execute(req) is SuccessResult
    }

    /**
     * Bind source access and host approval storage to one plugin.
     *
     * @param key Plugin identity for later requests and decisions.
     * @return Gateway that uses this app's plugin library.
     */
    internal fun gateway(key: SourceKey): SourceGateway =
        InstalledSource(sources, pluginLibrary, key)

    override fun newImageLoader(context: Context): ImageLoader =
        ImageLoader.Builder(context)
            .eventListenerFactory {
                if (it.data is SourcePicture) {
                    coverColorWorker
                } else {
                    EventListener.NONE
                }
            }
            .components {
                val _ = add(
                    SourcePictureLoader(
                        http,
                        { browserAgent },
                        sources,
                        ::pictureRules
                    )
                )
                val _ = add(OkHttpNetworkFetcherFactory(http))
            }.build()

    private suspend fun pictureRules(key: SourceKey): HostRules =
        pluginStore.data.first().find(key)?.hosts
            ?: throw IOException("Source is unavailable")

    private fun download(url: String): String {
        val req = Request.Builder().url(url)
            .tag(HostCheck::class.java, httpsOnly).build()
        return http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("HTTP ${res.code}")
            if (res.body.source().request(PLUGIN_LIMIT_BYTES + 1L)) {
                throw IOException("Download exceeds 5 MB")
            }
            res.body.string()
        }
    }
}

private val httpsOnly = HostCheck {
    if (!it.isHttps) throw IOException("Expected HTTPS")
}
