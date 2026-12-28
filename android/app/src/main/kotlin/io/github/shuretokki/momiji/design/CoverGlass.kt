package io.github.shuretokki.momiji.design

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private val FALLBACK_RIM_DP = 1.dp

/**
 * Add a glass edge to cover art in themes with lit edges.
 *
 * Android versions without runtime shaders get a shaded border.
 *
 * @param shape Shape of this cover's corners.
 * @return Modifier with a glass edge or border, or its receiver if
 *     this theme has flat edges.
 */
@Composable
internal fun Modifier.glassRim(shape: CornerBasedShape): Modifier =
    if (!MomijiTheme.colors.hasEdge) {
        this
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        glassLayer(shape)
    } else {
        val edge = MomijiTheme.colors.outline
        border(FALLBACK_RIM_DP, RimLight(edge.top, edge.bottom), shape)
    }

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Modifier.glassLayer(shape: CornerBasedShape): Modifier {
    val shader = remember { RuntimeShader(COVER_GLASS) }
    val layer = remember(shader, shape) {
        var bounds = Size.Zero
        var scale = 0f
        var effect: RenderEffect? = null
        Modifier.graphicsLayer {
            val changed = size != bounds || density != scale
            if (changed && !size.isEmpty()) {
                bounds = size
                scale = density
                val r = shape.topStart.toPx(size, this)
                shader.setFloatUniform(
                    "bounds",
                    size.width,
                    size.height
                )
                shader.setFloatUniform(
                    "radius",
                    r.coerceIn(0f, size.minDimension / 2f)
                )
                shader.setFloatUniform("density", scale)
                effect = AndroidRenderEffect.createRuntimeShaderEffect(
                    shader,
                    "picture"
                ).asComposeRenderEffect()
            }
            renderEffect = effect
        }
    }
    return then(layer)
}

private const val COVER_GLASS = """
    uniform shader picture;
    uniform float2 bounds;
    uniform float radius;
    uniform float density;

    const float MIN_RIM_DP = 4.0;
    const float MAX_RIM_DP = 9.0;
    const float LINE_OFFSET_DP = 0.6;
    const float LINE_HALF_WIDTH_DP = 0.65;
    const float RIM_FRACTION = 0.075;
    const float BEND_FRACTION = 0.8;
    const float COLOR_SPLIT = 0.05;
    const float SHINE_STRENGTH = 0.14;
    const float LINE_STRENGTH = 0.32;

    half4 readPicture(float2 p) {
        float2 hi = max(float2(0.5), bounds - 0.51);
        return unpremul(picture.eval(clamp(p, float2(0.5), hi)));
    }

    half4 main(float2 xy) {
        float2 mid = bounds * 0.5;
        float2 p = xy - mid;
        float2 q = abs(p) - mid + radius;
        float2 o = max(q, 0.0);
        float len = length(o);
        float d = len + min(max(q.x, q.y), 0.0) - radius;
        float rim = clamp(bounds.x * RIM_FRACTION,
                          MIN_RIM_DP * density, MAX_RIM_DP * density);
        float t = saturate(1.0 + d / rim);
        if (t == 0.0) {
            return picture.eval(xy);
        }
        float2 n = q.x > 0.0 && q.y > 0.0 ? o / len :
            (q.x > q.y ? float2(1.0, 0.0) : float2(0.0, 1.0));
        n *= sign(p);
        float2 push = n * (rim * BEND_FRACTION * pow(t, 2.5));
        // same light as RimLight: two corners lit, both others dim.
        float along = dot(xy, bounds.yx) / (bounds.x * bounds.y);
        float lit = saturate(abs(along - 1.0));
        float e = saturate(1.0 - abs(d + LINE_OFFSET_DP * density) /
                           (LINE_HALF_WIDTH_DP * density));
        float add = SHINE_STRENGTH * pow(t, 3.0) * lit +
                    e * LINE_STRENGTH * (0.22 + 0.78 * lit);
        float dim = 1.0 - 0.88 * SHINE_STRENGTH * t * (1.0 - t) *
                    (1.0 - lit);

        half4 g = readPicture(xy - push);
        half r = readPicture(xy - push * (1.0 - COLOR_SPLIT)).r;
        half b = readPicture(xy - push * (1.0 + COLOR_SPLIT)).b;
        half3 rgb = half3(r, g.g, b);
        half a = half(saturate(0.5 - d)) * g.a;
        return half4(saturate(rgb * half(dim) + half(add)) * a, a);
    }
"""
