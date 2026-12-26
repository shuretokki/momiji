package io.github.shuretokki.sonnet.design

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.createFontFamilyResolver

/**
 * Draw text at its own weight, without a phone's extra boldness.
 *
 * Fonts with only two weights turn fully bold when a phone adds some.
 */
@Composable
internal fun PlainWeight(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    val fonts = remember(ctx, cfg) {
        createFontFamilyResolver(ctx.withoutExtraWeight(cfg))
    }
    CompositionLocalProvider(
        LocalFontFamilyResolver provides fonts,
        content = content
    )
}

private fun Context.withoutExtraWeight(cfg: Configuration): Context {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    val plain = Configuration(cfg).apply { fontWeightAdjustment = 0 }
    return createConfigurationContext(plain)
}
