package com.shayor.screenon.ui

import android.graphics.RuntimeShader
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val OrbSize = 272.dp
private val LayerSize = 364.dp
private const val TURN = 2f * PI.toFloat()

/** Points around the drop's outline and across its surface: enough to look like curves. */
private const val OUTLINE = 120
private const val SURFACE = 48
private const val BUBBLES = 8
private const val SLIVER = 24

/** How full the drop looks for the share of time left: never to the brim, so its surface always shows. */
private fun fullness(level: Float): Float = if (level <= 0f) 0f else 0.10f + 0.70f * level

/** Time between pictures while the liquid only drifts: about 25 a second, which is plenty for slow waves. */
private const val DRIFT_FRAME_MS = 40L

/**
 * A drop of glass holding the time that's left as glowing liquid: filled when the screen is turned
 * on, sinking as the time runs out, and empty when it's off. Its waves keep rolling gently and
 * bubbles keep rising for as long as the app is open. Whenever [stir] changes, the liquid is shaken:
 * the surface rolls hard and the drop itself wobbles, calming down within a few seconds.
 *
 * Kept cheap: the glass is stored as pictures behind and in front, and the gentle motion redraws only
 * the liquid between them, worked out by the GPU in one go ([LiquidShader], Android 13+) and at a
 * fraction of the rate of a fast screen. It stops while the drop is empty, scrolled away or out of
 * sight, and with battery saver on or animations turned off.
 *
 * [energy] is the glow around it and [press] how far it's pushed in. Both, and everything that
 * moves here, are read only while drawing.
 */
@Composable
internal fun Orb(
    level: Float,
    stir: Any?,
    energy: () -> Float,
    press: () -> Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val glass = glass()
    val colors = MaterialTheme.colorScheme
    val accent = glass.glow
    val fill = remember { Animatable(0f) }
    LaunchedEffect(level) {
        // It overshoots and swings back when it fills. Emptied, there's nothing left to swing.
        val damping = if (level <= 0f) Spring.DampingRatioNoBouncy else 0.5f
        fill.animateTo(fullness(level), spring(damping, stiffness = if (level <= 0f) 60f else 26f, visibilityThreshold = 0.0005f))
    }

    // How rough it is, and how far its waves have travelled. They slow down together, so it comes to
    // rest rather than stopping.
    val rough = remember { Animatable(0f) }
    val travel = remember { Animatable(0f) }
    LaunchedEffect(stir) {
        launch { travel.animateTo(travel.value + 30f, tween(5200, easing = LinearOutSlowInEasing)) }
        rough.animateTo(1f, tween(220))
        rough.animateTo(0f, tween(4900, easing = LinearOutSlowInEasing))
    }

    // The drift of the liquid on its own, and how much of it there is: it fades in and out.
    val drift = remember { mutableFloatStateOf(0f) }
    val calm = remember { mutableFloatStateOf(0f) }
    val place = remember { Place() }
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val filled = level > 0f
    LaunchedEffect(filled, lifecycle) {
        if (!filled || coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        val power = context.getSystemService(PowerManager::class.java)
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (power?.isPowerSaveMode == true) return@repeatOnLifecycle
            var last = SystemClock.uptimeMillis()
            while (true) {
                delay(DRIFT_FRAME_MS)
                val now = SystemClock.uptimeMillis()
                val passed = ((now - last) / 1000f).coerceAtMost(0.1f)
                last = now
                if (place.at?.takeIf { it.isAttached }?.boundsInRoot()?.isEmpty != false) {
                    delay(300)
                    continue
                }
                calm.floatValue = (calm.floatValue + passed * 0.8f).coerceAtMost(1f)
                drift.floatValue += passed * 1.5f
            }
        }
    }

    val outline = remember { Path() }
    val near = remember { Path() }
    val far = remember { Path() }
    val sliver = remember { Path() }
    val liquid = remember { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) LiquidShader() else null }
    Box(
        modifier
            .size(OrbSize)
            .place(place)
            .graphicsLayer {
                val s = 1f - 0.05f * press()
                scaleX = s
                scaleY = s
            },
        contentAlignment = Alignment.Center,
    ) {
        // Behind: the glow, the shadow and the back of the glass.
        Layer(stored = true) {
            val on = energy().coerceIn(0f, 1f)
            val radius = orbRadius()
            if (on > 0f) {
                val halo = radius * 1.5f
                drawCircle(
                    Brush.radialGradient(
                        0.5f to accent.copy(alpha = 0.26f),
                        0.72f to accent.copy(alpha = 0.10f),
                        1f to accent.copy(alpha = 0f),
                        center = center,
                        radius = halo,
                    ),
                    halo,
                    alpha = on,
                )
            }
            // A soft shadow underneath, as if it floated just off the page.
            val under = Offset(center.x, center.y + radius * 0.10f)
            drawCircle(
                Brush.radialGradient(
                    0.80f to glass.shadow.copy(alpha = glass.shadow.alpha * 0.55f),
                    1f to glass.shadow.copy(alpha = 0f),
                    center = under,
                    radius = radius * 1.12f,
                ),
                radius * 1.12f,
                under,
            )
            outline.drop(center, radius, rough.value, travel)
            drawPath(outline, colors.background)
            drawPath(outline, glass.fill)
        }
        // The liquid: the only layer redrawn while it drifts.
        Layer {
            val full = fill.value
            if (full <= 0.002f) return@Layer
            val wild = rough.value
            val gentle = calm.floatValue
            val phase = travel.value + drift.floatValue
            val radius = orbRadius()
            val surface = center.y + radius - 2 * radius * full
            val swing = (1.5.dp + 2.5.dp * gentle + 7.5.dp * wild).toPx()
            val stirred = maxOf(wild, gentle * 0.8f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && liquid != null) {
                with(liquid) { draw(radius, surface, swing, phase, travel, wild, stirred, full, accent) }
                return@Layer
            }
            far.surface(center, radius, surface - 2.dp.toPx(), swing, phase * 0.8f + 2.2f, wild)
            near.surface(center, radius, surface, swing, phase, wild)
            outline.drop(center, radius, wild, travel)
            clipPath(outline) {
                drawPath(far, accent.copy(alpha = 0.22f))
                drawPath(
                    near,
                    Brush.verticalGradient(
                        0f to accent.copy(alpha = 0.52f),
                        0.55f to accent.copy(alpha = 0.30f),
                        1f to accent.copy(alpha = 0.58f),
                        startY = surface,
                        endY = center.y + radius,
                    ),
                )
                bubbles(radius, surface, phase, stirred, Color.White)
                // Light through the liquid gathers at the bottom of the drop.
                val pool = Offset(center.x + radius * 0.12f, center.y + radius * 0.98f)
                val spread = radius * 0.8f * (full * 3f).coerceIn(0.05f, 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0f)), pool, spread,
                    ),
                    spread,
                    pool,
                )
                drawPath(near, Color.White.copy(alpha = 0.45f), style = Stroke(1.25.dp.toPx()))
            }
        }
        // In front: the reflections and the rim.
        Layer(stored = true) {
            val radius = orbRadius()
            shine(sliver, radius, glass)
            outline.drop(center, radius, rough.value, travel)
            drawPath(outline, glass.edge, style = Stroke(1.5.dp.toPx()))
        }
        content()
    }
}

/**
 * A layer of the drop on its own, so it can be redrawn without the others. [stored], it's kept as a
 * picture too, and isn't even drawn again when what's next to it changes. It's larger than the drop,
 * so the glow isn't cut off.
 */
@Composable
private fun Layer(stored: Boolean = false, draw: DrawScope.() -> Unit) {
    val strategy = if (stored) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    Spacer(Modifier.requiredSize(LayerSize).graphicsLayer { compositingStrategy = strategy }.drawBehind(draw))
}

private fun DrawScope.orbRadius(): Float = OrbSize.toPx() / 2 * 0.88f

/**
 * The outline: a circle at rest, gently out of round while [wild]. Its phase is only read then, so a
 * drop at rest isn't redrawn for it.
 */
private fun Path.drop(center: Offset, radius: Float, wild: Float, travel: Animatable<Float, *>) {
    rewind()
    if (wild <= 0f) {
        addOval(Rect(center, radius))
        return
    }
    val phase = travel.value
    for (i in 0 until OUTLINE) {
        val a = i * TURN / OUTLINE
        val out = 0.026f * sin(2 * a + phase * 0.9f) + 0.016f * sin(3 * a - phase * 1.2f) + 0.008f * sin(5 * a + phase)
        val r = radius * (1f + wild * out)
        val x = center.x + r * cos(a)
        val y = center.y + r * sin(a)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** The liquid below a rolling surface at [level], wider than the drop: the outline cuts it to shape. */
private fun Path.surface(center: Offset, radius: Float, level: Float, swing: Float, phase: Float, wild: Float) {
    rewind()
    val wide = radius * 1.15f
    for (i in 0..SURFACE) {
        val u = -1f + 2f * i / SURFACE
        val wave = sin(u * 4.2f + phase) + 0.45f * sin(u * 7.3f - phase * 1.35f)
        // It also leans from side to side as a whole.
        val lean = u * radius * 0.10f * wild * sin(phase * 0.7f)
        val x = center.x + u * wide
        val y = level + swing * wave + lean
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    lineTo(center.x + wide, center.y + wide)
    lineTo(center.x - wide, center.y + wide)
    close()
}

private fun DrawScope.bubbles(radius: Float, surface: Float, phase: Float, wild: Float, color: Color) {
    if (wild <= 0.01f) return
    val bottom = center.y + radius
    for (k in 0 until BUBBLES) {
        val seed = k * 0.618f % 1f
        val up = (phase * (0.045f + 0.03f * seed) + seed) % 1f
        val x = center.x + radius * (seed * 1.3f - 0.65f) + 5.dp.toPx() * sin(phase + k)
        val y = bottom + (surface - bottom) * up
        // They fade in from the bottom and burst at the surface.
        val alpha = wild * 0.5f * sin(PI.toFloat() * up)
        val size = (1.5f + 2.5f * ((k * 0.37f) % 1f)).dp.toPx()
        drawCircle(color.copy(alpha = alpha * 0.35f), size, Offset(x, y))
        drawCircle(color.copy(alpha = alpha), size, Offset(x, y), style = Stroke(0.75.dp.toPx()))
    }
}

/** Reflections on the glass itself: a long one facing the light and a faint one opposite, each a sliver that thins out to its ends. */
private fun DrawScope.shine(sliver: Path, radius: Float, glass: Glass) {
    fun draw(at: Float, start: Float, sweep: Float, width: Float, alpha: Float) {
        // A few slivers inside each other, so the edges are soft.
        for (layer in 1..4) {
            val thick = width * layer / 4
            sliver.rewind()
            for (side in 0..1) for (k in 0..SLIVER) {
                val t = (if (side == 0) k else SLIVER - k) / SLIVER.toFloat()
                val a = (start + sweep * t) * TURN / 360f
                val r = radius * at + (if (side == 0) thick else -thick) / 2 * sin(PI.toFloat() * t)
                val x = center.x + r * cos(a)
                val y = center.y + r * sin(a)
                if (side == 0 && k == 0) sliver.moveTo(x, y) else sliver.lineTo(x, y)
            }
            sliver.close()
            drawPath(sliver, Color.White.copy(alpha = alpha * glass.rim / 4))
        }
    }
    draw(at = 0.89f, start = 190f, sweep = 84f, width = 10.dp.toPx(), alpha = 0.85f)
    draw(at = 0.92f, start = 16f, sweep = 56f, width = 6.dp.toPx(), alpha = 0.5f)
}

/** The liquid of [Orb] as one shader: the same waves, bubbles and light as the paths draw on older versions. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class LiquidShader {
    private val shader = RuntimeShader(SOURCE)
    private val brush = ShaderBrush(shader)
    private val bubble = FloatArray(BUBBLES * 4)

    fun DrawScope.draw(
        radius: Float, surface: Float, swing: Float, phase: Float, travel: Animatable<Float, *>, wild: Float,
        stirred: Float, full: Float, color: Color,
    ) {
        val bottom = center.y + radius
        for (k in 0 until BUBBLES) {
            val seed = k * 0.618f % 1f
            val up = (phase * (0.045f + 0.03f * seed) + seed) % 1f
            bubble[k * 4] = center.x + radius * (seed * 1.3f - 0.65f) + 5.dp.toPx() * sin(phase + k)
            bubble[k * 4 + 1] = bottom + (surface - bottom) * up
            bubble[k * 4 + 2] = (1.5f + 2.5f * ((k * 0.37f) % 1f)).dp.toPx()
            bubble[k * 4 + 3] = stirred * 0.5f * sin(PI.toFloat() * up)
        }
        shader.setFloatUniform("bubble", bubble)
        shader.setFloatUniform("drop", center.x, center.y, radius)
        shader.setFloatUniform("surface", surface)
        shader.setFloatUniform("swing", swing)
        // Kept small, so the GPU's sines stay exact however long the app is open.
        shader.setFloatUniform("phase", phase % TURN, (phase * 1.35f) % TURN, (phase * 0.8f + 2.2f) % TURN, (phase * 1.08f + 2.97f) % TURN)
        // Read only while it's wild, like the outline the glass is drawn with.
        val turn = if (wild > 0f) travel.value else 0f
        shader.setFloatUniform("turn", turn)
        shader.setFloatUniform("wild", wild)
        shader.setFloatUniform("lean", 0.115f * wild * sin(phase * 0.7f))
        shader.setFloatUniform("pool", radius * 0.8f * (full * 3f).coerceIn(0.05f, 1f))
        shader.setFloatUniform("line", 0.625.dp.toPx())
        shader.setColorUniform("color", color.toArgb())
        val reach = radius * 1.06f
        drawRect(brush, center - Offset(reach, reach), Size(reach * 2, reach * 2))
    }

    private companion object {
        const val SOURCE = """
            uniform float4 bubble[8];  // centre, radius, strength
            uniform float3 drop;       // centre, radius
            uniform float surface;
            uniform float swing;
            uniform float4 phase;      // of the two waves of the near surface, then of the far one
            uniform float turn;
            uniform float wild;
            uniform float lean;
            uniform float pool;
            uniform float line;
            layout(color) uniform half4 color;

            half4 over(half4 top, half4 under) { return top + under * (1.0 - top.a); }

            half4 main(float2 p) {
                float2 d = p - drop.xy;
                float r = drop.z;
                if (wild > 0.0) {
                    float a = atan(d.y, d.x);
                    r *= 1.0 + wild * (0.026 * sin(2.0 * a + turn * 0.9) + 0.016 * sin(3.0 * a - turn * 1.2)
                        + 0.008 * sin(5.0 * a + turn));
                }
                float inside = clamp(r - length(d) + 0.5, 0.0, 1.0);
                if (inside <= 0.0) return half4(0.0);

                float u = d.x / (drop.z * 1.15);
                float tilt = u * drop.z * lean;
                float near = surface + tilt + swing * (sin(u * 4.2 + phase.x) + 0.45 * sin(u * 7.3 - phase.y));
                float far = surface - 4.0 + tilt + swing * (sin(u * 4.2 + phase.z) + 0.45 * sin(u * 7.3 - phase.w));
                half4 c = half4(color.rgb, 1.0) * half(0.22 * clamp(p.y - far + 0.5, 0.0, 1.0));

                float deep = clamp((p.y - surface) / max(drop.y + drop.z - surface, 1.0), 0.0, 1.0);
                float body = deep < 0.55 ? mix(0.52, 0.30, deep / 0.55) : mix(0.30, 0.58, (deep - 0.55) / 0.45);
                c = over(half4(color.rgb, 1.0) * half(body * clamp(p.y - near + 0.5, 0.0, 1.0)), c);

                for (int i = 0; i < 8; i++) {
                    float e = length(p - bubble[i].xy) - bubble[i].z;
                    float fill = 0.35 * clamp(0.5 - e, 0.0, 1.0);
                    float ring = clamp(line * 0.6 + 0.5 - abs(e), 0.0, 1.0);
                    c = over(half4(half(max(fill, ring) * bubble[i].w)), c);
                }

                float lit = 1.0 - length(d - drop.z * float2(0.12, 0.98)) / pool;
                c = over(half4(half(0.26 * clamp(lit, 0.0, 1.0))), c);
                c = over(half4(half(0.45 * clamp(line + 0.5 - abs(p.y - near), 0.0, 1.0))), c);
                return c * half(inside);
            }
        """
    }
}
