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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.PageHeader
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import okhttp3.HttpUrl

@Composable
internal fun VerificationDialog(
    url: HttpUrl,
    onClose: () -> Unit,
    onDone: () -> Unit
) {
    var host by remember(url) { mutableStateOf(url.host) }
    var loading by remember(url) { mutableStateOf(true) }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxSize().background(
                SonnetTheme.colors.pageFill
            )
                .safeDrawingPadding()
        ) {
            VerificationHeader(host, onClose, onDone)
            if (loading) {
                LinearProgressIndicator(
                    Modifier.fillMaxWidth()
                )
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        configure(url, onClose) { next ->
                            loading = next != null
                            if (next != null) host = next
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
                onRelease = WebView::destroy
            )
        }
    }
}

@Composable
private fun VerificationHeader(
    host: String,
    onClose: () -> Unit,
    onDone: () -> Unit
) = Row(verticalAlignment = Alignment.CenterVertically) {
    PageHeader(host, Modifier.weight(1f)) {
        SonnetIconButton(
            R.drawable.ph_x,
            stringResource(R.string.verify_close),
            onClose
        )
    }
    TextButton(onDone) { Text(stringResource(R.string.verify_done)) }
}

private fun WebView.configure(
    url: HttpUrl,
    onRendererGone: () -> Unit,
    onLoadingHost: (String?) -> Unit
) {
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
        VerificationClient(url, onRendererGone, onLoadingHost)
    loadUrl(url.toString())
}

// lint suppression -- human verification requires scripts
@SuppressLint("SetJavaScriptEnabled")
private fun WebSettings.enableVerificationScripts() {
    javaScriptEnabled = true
}

private class VerificationClient(
    private val site: HttpUrl,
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
        val next = site.verificationDestination(url)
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
            site.verificationDestination(req.url.toString()) == null
}
