package io.github.shuretokki.sonnet.source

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
 * @param profile WebView profile to use if profiles are supported.
 * @param onCancel Action on dismissal or loss of a browser renderer.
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
 * Release this browser when this view leaves composition.
 *
 * @param site Host to name until a page loads.
 * @param onDone Call when a person presses Done.
 * @param openWeb Create and start a WebView. Report a host during
 *     loading and null to clear its loading indicator.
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

/**
 * Prepare a browser for a site sign-in or verification check.
 *
 * Call before loading pages or using other WebView methods. Apply
 * navigation restrictions to main pages and disable downloads.
 *
 * @param url Starting site used to check main page destinations.
 * @param profile Named sign-in profile if available, or null for a
 *     browser check using shared WebView storage.
 * @param onRendererGone Action when this browser loses its renderer.
 * @param onLoadingHost Action that receives a loading host name or
 *     null when a page finishes.
 */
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
