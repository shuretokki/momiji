package io.github.shuretokki.sonnet.verify

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import io.github.shuretokki.sonnet.design.SonnetTheme
import okhttp3.HttpUrl

/**
 * Let a person complete a site's browser check.
 *
 * @param url Page that asked for a check.
 * @param profile Web view profile to use. Null uses a shared one.
 * @param onCancel Call when a person leaves without pressing Done.
 * @param onDone Call when a person presses Done.
 */
@Composable
internal fun VerificationDialog(
    url: HttpUrl,
    profile: String?,
    onCancel: () -> Unit,
    onDone: () -> Unit
) {
    var host by remember(url) { mutableStateOf(url.host) }
    var loading by remember(url) { mutableStateOf(true) }
    var web by remember(url) { mutableStateOf<WebView?>(null) }
    val full = DialogProperties(usePlatformDefaultWidth = false)
    Dialog(onCancel, full) {
        Column(
            Modifier.fillMaxSize()
                .background(SonnetTheme.colors.page)
                .safeDrawingPadding()
        ) {
            VerificationHeader(host, loading, { web?.reload() }, onDone)
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        web = this
                        configure(url, profile, onCancel) { next ->
                            loading = next != null
                            if (next != null) host = next
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
                onRelease = {
                    web = null
                    it.destroy()
                }
            )
        }
    }
}

private fun WebView.configure(
    url: HttpUrl,
    profile: String?,
    onRendererGone: () -> Unit,
    onLoadingHost: (String?) -> Unit
) {
    // set a profile before any other web view call
    if (
        WebViewFeature.isFeatureSupported(
            WebViewFeature.MULTI_PROFILE
        ) &&
        profile != null
    ) {
        WebViewCompat.setProfile(this, profile)
    }
    val _ = settings.apply {
        enableVerificationScripts()
        domStorageEnabled = true
        allowFileAccess = false
        allowContentAccess = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        setGeolocationEnabled(false)
    }
    setDownloadListener { _, _, _, _, _ -> }
    webViewClient =
        VerificationClient(
            url,
            signingIn = profile != null,
            onRendererGone,
            onLoadingHost
        )
    loadUrl(url.toString())
}

// lint suppression -- human verification requires scripts
@SuppressLint("SetJavaScriptEnabled")
private fun WebSettings.enableVerificationScripts() {
    javaScriptEnabled = true
}

private class VerificationClient(
    private val site: HttpUrl,
    private val signingIn: Boolean,
    private val onRendererGone: () -> Unit,
    private val onLoadingHost: (String?) -> Unit
) : WebViewClient() {
    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest
    ): Boolean = blocksNavigation(request)

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? = if (blocksNavigation(request)) {
        WebResourceResponse(null, null, null)
    } else {
        null
    }

    override fun onPageStarted(
        view: WebView,
        url: String,
        favicon: Bitmap?
    ) {
        val next = site.verificationDestination(url, signingIn)
        if (next ==
            null
        ) {
            view.stopLoading()
        } else {
            onLoadingHost(next.host)
        }
    }

    override fun onPageFinished(view: WebView, url: String) =
        onLoadingHost(null)

    override fun onRenderProcessGone(
        view: WebView,
        detail: RenderProcessGoneDetail
    ): Boolean {
        onRendererGone()
        return true
    }

    private fun blocksNavigation(req: WebResourceRequest): Boolean =
        req.isForMainFrame &&
            site.verificationDestination(
                req.url.toString(),
                signingIn
            ) == null
}
