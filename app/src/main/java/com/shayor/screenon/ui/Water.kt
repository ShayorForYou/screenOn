package com.shayor.screenon.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.pow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** One kind of ripple: how far it bends what it passes, how wide its crest is, how far and how long it runs. */
internal class Splash(val push: Dp, val crest: Dp, val reach: Dp, val millis: Int) {
    companion object {
        /** The screen turning on or off: runs across the whole page. */
        val Page = Splash(push = 15.dp, crest = 58.dp, reach = 860.dp, millis = 1400)

        /** A choice made in one control: stays around it. */
        val Control = Splash(push = 4.dp, crest = 20.dp, reach = 130.dp, millis = 750)
    }
}

private const val WAVES = 4

/**
 * The page as the surface of water. A [drop] sends a ring outwards that bends everything it passes
 * and catches a little light on its crest, then dies away. While nothing moves there is no effect on
 * the page at all, so it costs nothing at rest.
 *
 * The bending needs a runtime shader (Android 13+). Older versions simply go without it.
 */
@Stable
internal class Water(private val scope: CoroutineScope) {
    internal class Wave {
        var at = Offset.Zero
        var splash = Splash.Control
        val time = mutableFloatStateOf(1f)
        var job: Job? = null
    }

    private val waves = List(WAVES) { Wave() }
    private var next = 0
    internal var surface: LayoutCoordinates? = null
    private val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) WaterEffect() else null

    /** Starts a ripple at [at], a point inside the element placed at [from]. */
    fun drop(from: LayoutCoordinates?, at: Offset, splash: Splash) {
        val page = surface?.takeIf { it.isAttached } ?: return
        if (effect == null || from == null || !from.isAttached) return
        val wave = waves[next]
        next = (next + 1) % WAVES
        wave.job?.cancel()
        wave.at = page.localPositionOf(from, at)
        wave.splash = splash
        wave.job = scope.launch {
            animate(0f, 1f, animationSpec = tween(splash.millis, easing = LinearEasing)) { t, _ -> wave.time.floatValue = t }
        }
    }

    internal fun render(size: Size, density: Density): androidx.compose.ui.graphics.RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || effect == null) return null
        if (waves.all { it.time.floatValue >= 1f } || size.minDimension < 1f) return null
        return effect.of(waves, size, density)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class WaterEffect {
    private val shader = RuntimeShader(SOURCE)
    private val rings = FloatArray(WAVES * 4)
    private val crests = FloatArray(WAVES)

    fun of(waves: List<Water.Wave>, size: Size, density: Density): androidx.compose.ui.graphics.RenderEffect = with(density) {
        waves.forEachIndexed { i, w ->
            val t = w.time.floatValue
            // Quick to leave, slower as it widens; it swells in, then loses its strength as it goes.
            val swell = (t / 0.10f).coerceAtMost(1f)
            rings[i * 4] = w.at.x
            rings[i * 4 + 1] = w.at.y
            rings[i * 4 + 2] = w.splash.reach.toPx() * (1f - (1f - t).pow(1.5f))
            rings[i * 4 + 3] = w.splash.push.toPx() * swell * (1f - t).pow(1.3f)
            crests[i] = w.splash.crest.toPx() * (0.6f + 0.4f * t)
        }
        shader.setFloatUniform("ring", rings)
        shader.setFloatUniform("crest", crests)
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("shine", 0.085f / 10.dp.toPx())
        // The effect copies the uniforms when it's made, so each frame needs its own.
        RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }

    private companion object {
        const val SOURCE = """
            uniform shader content;
            uniform float4 ring[4];   // centre, radius, strength in px
            uniform float crest[4];
            uniform float2 size;
            uniform float shine;

            half4 at(float2 p) { return content.eval(clamp(p, float2(0.5), size - 0.5)); }

            half4 main(float2 p) {
                float2 push = float2(0.0);
                float light = 0.0;
                for (int i = 0; i < 4; i++) {
                    float2 d = p - ring[i].xy;
                    float r = max(length(d), 0.001);
                    float u = (r - ring[i].z) / crest[i];
                    float slope = u * exp(-u * u) * 2.33 * ring[i].w;
                    push += d / r * slope;
                    light -= slope * dot(d / r, float2(0.5, 0.86));
                }
                // More light than shade: a dark trough would look like a smudge on the page.
                light = light > 0.0 ? light : light * 0.35;
                // Red and blue bend a little less and more than green, as they do in glass.
                half4 c = at(p - push);
                c.r = at(p - push * 0.88).r;
                c.b = at(p - push * 1.12).b;
                c.rgb = clamp(c.rgb + half(light * shine), half3(0.0), half3(c.a));
                return c;
            }
        """
    }
}

/** The page's water, for any control to drop a ripple into. */
internal val LocalWater = staticCompositionLocalOf<Water?> { null }

@Composable
internal fun rememberWater(): Water {
    val scope = rememberCoroutineScope()
    return remember(scope) { Water(scope) }
}

/** Makes this element the surface that ripples run over. */
internal fun Modifier.water(water: Water): Modifier = this
    .onPlaced { water.surface = it }
    .graphicsLayer { renderEffect = water.render(size, this) }

/** Remembers where an element is on the page, so a ripple can start from it. */
internal class Place {
    var at: LayoutCoordinates? = null

    /** A ripple from the point [x], [y] of the way across the element. */
    fun drop(water: Water?, splash: Splash, x: Float = 0.5f, y: Float = 0.5f) {
        val here = at?.takeIf { it.isAttached } ?: return
        water?.drop(here, Offset(here.size.width * x, here.size.height * y), splash)
    }
}

internal fun Modifier.place(place: Place): Modifier = onPlaced { place.at = it }
