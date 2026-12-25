package io.github.shuretokki.sonnet

import android.app.Application
import android.content.Context
import android.webkit.WebSettings.getDefaultUserAgent
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import io.github.shuretokki.sonnet.plugin.HostCheck
import io.github.shuretokki.sonnet.plugin.InstalledSource
import io.github.shuretokki.sonnet.plugin.PLUGIN_LIMIT_BYTES
import io.github.shuretokki.sonnet.plugin.PageLoader
import io.github.shuretokki.sonnet.plugin.PluginLibrary
import io.github.shuretokki.sonnet.plugin.SourceGateway
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.Sources
import io.github.shuretokki.sonnet.plugin.pluginStore
import io.github.shuretokki.sonnet.plugin.publicNetwork
import java.io.IOException
import okhttp3.OkHttpClient
import okhttp3.Request

class SonnetApplication :
    Application(),
    SingletonImageLoader.Factory {
    private val http by lazy {
        OkHttpClient.Builder().publicNetwork().build()
    }
    val pageLoader by lazy { PageLoader(getDefaultUserAgent(this)) }
    val pluginLibrary by lazy {
        val dir = filesDir.resolve("plugins")
        PluginLibrary(::download, dir, pluginStore)
    }
    val sources by lazy { Sources(this, pageLoader, pluginLibrary) }

    internal fun gateway(key: SourceKey): SourceGateway =
        InstalledSource(sources, pluginLibrary, key)

    override fun newImageLoader(context: Context): ImageLoader =
        ImageLoader.Builder(context).components {
            val _ = add(OkHttpNetworkFetcherFactory(http))
        }.build()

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
