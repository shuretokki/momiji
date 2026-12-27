package io.github.shuretokki.sonnet.source

import android.content.Context
import android.view.MotionEvent
import android.webkit.CookieManager
import android.webkit.WebView
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetSheet
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens
import io.github.shuretokki.sonnet.verify.VerificationCheck
import okhttp3.HttpUrl

private const val SHEET_HEIGHT_FRACTION = 0.60f

/**
 * Let a person complete a site's browser check in a sheet.
 *
 * @param url Page that asked for a check.
 * @param profile WebView profile to use when supported. Null uses
 *     a shared profile.
 * @param onCancel Action on dismissal or loss of a browser renderer.
 * @param onDone Action once when a check passes or someone taps Done.
 */
@Composable
internal fun VerificationSheet(
    url: HttpUrl,
    profile: String?,
    onCancel: () -> Unit,
    onDone: () -> Unit
) = key(url, profile) {
    val check = remember { VerificationCheck() }
    val done by rememberUpdatedState(onDone)
    val leave by rememberUpdatedState(onCancel)
    val close = { check.finish(leave) }
    SonnetSheet(close) {
        LaunchedEffect(check) { check.poll { done() } }
        Column(Modifier.fillMaxHeight(SHEET_HEIGHT_FRACTION)) {
            Text(
                stringResource(R.string.verify_title),
                Modifier.padding(horizontal = Dimens.spaceMd)
                    .semantics { heading() },
                color = SonnetTheme.colors.text,
                style = SonnetTheme.text.heading
            )
            VerificationBrowser(
                url.host,
                { check.finish(done) }
            ) { ctx, onLoadingHost ->
                CheckWebView(ctx).apply {
                    configure(url, profile, close) { next ->
                        onLoadingHost(next)
                        if (next == null) check.inspect(done)
                    }
                    isNestedScrollingEnabled = false
                    watchCookies(url, check)
                    loadUrl(url.toString())
                }
            }
        }
    }
}

private fun WebView.watchCookies(
    url: HttpUrl,
    check: VerificationCheck
) {
    val jar = if (
        WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
    ) {
        WebViewCompat.getProfile(this).cookieManager
    } else {
        CookieManager.getInstance()
    }
    val href = url.toString()
    check.watch { jar.getCookie(href) }
}

private class CheckWebView(context: Context) : WebView(context) {
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        // claim touch on down. Compose checks drag slop on moves.
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            parent?.requestDisallowInterceptTouchEvent(true)
        }
        return super.dispatchTouchEvent(event)
    }
}
