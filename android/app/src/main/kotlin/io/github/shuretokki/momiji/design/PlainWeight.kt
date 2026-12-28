package io.github.shuretokki.momiji.design

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.createFontFamilyResolver

private const val BOLD_TEXT = 300

/**
 * Keep supported phones from adding unwanted weight to text.
 *
 * Fonts with only two weights turn fully bold when a phone adds some.
 *
 * @param keepBoldText Whether text still follows a phone's bold text
 *     option, which helps people who cannot read thin letters.
 * @param content Text and other content to draw with this font policy.
 */
@Composable
internal fun PlainWeight(
    keepBoldText: Boolean = false,
    content: @Composable () -> Unit
) {
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    val fonts = remember(ctx, cfg, keepBoldText) {
        createFontFamilyResolver(
            ctx.withoutExtraWeight(cfg, keepBoldText)
        )
    }
    CompositionLocalProvider(
        LocalFontFamilyResolver provides fonts,
        content = content
    )
}

private fun Context.withoutExtraWeight(
    cfg: Configuration,
    keepBoldText: Boolean
): Context {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        (keepBoldText && cfg.fontWeightAdjustment >= BOLD_TEXT)
    ) {
        return this
    }
    val plain = Configuration(cfg).apply { fontWeightAdjustment = 0 }
    return PlainContext(createConfigurationContext(plain))
}

/**
 * Keep a font weight override when loaders ask for app context.
 *
 * @param base Android context with an adjusted font weight setting.
 */
private class PlainContext(base: Context) : ContextWrapper(base) {
    override fun getApplicationContext(): Context = this
}
