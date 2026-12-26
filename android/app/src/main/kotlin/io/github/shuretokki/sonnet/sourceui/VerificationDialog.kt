package io.github.shuretokki.sonnet.sourceui

import android.annotation.SuppressLint
import android.content.Context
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
import io.github.shuretokki.sonnet.verify.verificationDestination
import okhttp3.HttpUrl

/**
 * Let a person sign in on a site's own pages.
 *
 * @param url First page to open.
 * @param profile Web view profile that keeps this sign-in.
 * @param onCancel Call when a person leaves without pressing Done.
 * @param onDone Call when a person presses Done.
 */
@Composable
internal fun VerificationDialog(
    url: HttpUrl,
    profile: String,
    onCancel: () -> Unit,
    onDone: () -> Unit
) {
    val full = DialogProperties(usePlatformDefaultWidth = false)
    Dialog(onCancel, full) {
        Column(
            Modifier.fillMaxSize()
                .background(SonnetTheme.colors.page)
                .safeDrawingPadding()
        ) {
            VerificationBrowser(url.host, onDone) {
                    ctx,
                    onLoadingHost
                ->
                WebView(ctx).apply {
                    configure(url, profile, onCancel, onLoadingHost)
                    loadUrl(url.toString())
                }
            }
        }
    }
}

/**
 * Show a site below its address, a reload button and Done.
 *
 * @param site Host to name until a page loads.
 * @param onDone Call when a person presses Done.
 * @param openWeb Create a loading web view that reports each host it
 *   loads, and null once a page is ready.
 */
@Composable
internal fun VerificationBrowser(
    site: String,
    onDone: () -> Unit,
    openWeb: (Context, onLoadingHost: (String?) -> Unit) -> WebView
) {
    var host by remember { mutableStateOf(site) }
    var loading by remember { mutableStateOf(true) }
    var web by remember { mutableStateOf<WebView?>(null) }
    VerificationHeader(host, loading, { web?.reload() }, onDone)
    AndroidView(
        factory = { ctx ->
            openWeb(ctx) { next ->
                loading = next != null
                if (next != null) host = next
            }.also { web = it }
        },
        modifier = Modifier.fillMaxSize(),
        onRelease = {
            web = null
            it.destroy()
        }
    )
}

internal fun WebView.configure(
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
