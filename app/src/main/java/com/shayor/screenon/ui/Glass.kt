package com.shayor.screenon.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.shayor.screenon.ui.theme.GlassShade
import com.shayor.screenon.ui.theme.GlowAqua
import com.shayor.screenon.ui.theme.KnobLit
import com.shayor.screenon.ui.theme.GlowTeal
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * The materials the page is made of. [fill] is the sheet of glass a card is cut from, with light
 * falling across it from one corner, and [edge] the light caught by its rim: bright at two opposite
 * corners, as on a real pane. [well] is a shallow recess in it and [line] a hairline across it.
 * [thumb] fills the piece of glass behind a chosen segment and [knob] the one on a slider or switch;
 * [shadow] is what they cast and [rim] how brightly their edges catch the light. [glow] is the light of
 * whatever is on.
 */
internal class Glass(
    val fill: Brush,
    val edge: Brush,
    val well: Color,
    val line: Color,
    val thumb: Color,
    val knob: Color,
    val shadow: Color,
    val rim: Float,
    val glow: Color,
)

private fun sheet(vararg alphas: Float): Brush = Brush.linearGradient(alphas.map { Color.White.copy(alpha = it) })

private val LightGlass = Glass(
    fill = sheet(0.74f, 0.50f, 0.60f),
    edge = sheet(1f, 0.45f, 0.95f),
    well = GlassShade.copy(alpha = 0.07f),
    line = GlassShade.copy(alpha = 0.07f),
    thumb = Color.White,
    knob = Color.White,
    shadow = GlassShade.copy(alpha = 0.24f),
    rim = 0.9f,
    glow = GlowAqua,
)
private val DarkGlass = Glass(
    fill = sheet(0.085f, 0.035f, 0.05f),
    edge = sheet(0.30f, 0.05f, 0.17f),
    well = Color.White.copy(alpha = 0.07f),
    line = Color.White.copy(alpha = 0.06f),
    thumb = Color.White.copy(alpha = 0.12f),
    knob = KnobLit.copy(alpha = 0.66f),
    shadow = Color.Black.copy(alpha = 0.42f),
    rim = 0.6f,
    glow = GlowTeal,
)

@Composable
internal fun glass(): Glass =
    if (MaterialTheme.colorScheme.background.luminance() > 0.5f) LightGlass else DarkGlass

// ───────────────────────────── touch ─────────────────────────────

/**
 * How everything answers a touch: light wells up under the finger and spreads as a soft ring to the
 * edges of the element, never past its shape, then fades. Keyboard focus lights the whole shape.
 */
internal data class TouchLight(private val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = Node(interactionSource, color)

    private class Node(private val source: InteractionSource, private val color: Color) : Modifier.Node(), DrawModifierNode {
        private val shown = Animatable(0f)
        private val spread = Animatable(1f)
        private var from = Offset.Unspecified

        override fun onAttach() {
            coroutineScope.launch {
                source.interactions.collectLatest { touch ->
                    when (touch) {
                        is PressInteraction.Press -> {
                            from = touch.pressPosition
                            spread.snapTo(0f)
                            // Not tied to the press: a quick tap still sends its ring all the way out.
                            this@Node.coroutineScope.launch { spread.animateTo(1f, tween(520, easing = LinearOutSlowInEasing)) }
                            shown.animateTo(1f, tween(90))
                        }
                        is FocusInteraction.Focus -> {
                            spread.snapTo(1f)
                            shown.animateTo(1f, tween(90))
                        }
                        is PressInteraction.Release -> {
                            shown.animateTo(1f, tween(60))
                            shown.animateTo(0f, tween(480))
                        }
                        is PressInteraction.Cancel, is FocusInteraction.Unfocus -> shown.animateTo(0f, tween(200))
                    }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            val strength = shown.value
            if (strength <= 0f) return
            val out = spread.value
            val at = if (from.isSpecified) from else center
            val radius = (size.maxDimension * (0.15f + 1.25f * out)).coerceAtLeast(1f)
            drawRect(
                Brush.radialGradient(
                    0f to color.copy(alpha = color.alpha * 0.7f),
                    0.62f to color.copy(alpha = color.alpha * 0.6f),
                    0.82f to color.copy(alpha = color.alpha * (0.6f + 0.9f * (1f - out))),
                    1f to color.copy(alpha = 0f),
                    center = at,
                    radius = radius,
                ),
                alpha = strength,
            )
        }
    }
}

/** Gives a little under the finger and springs back, like a soft drop. */
@Composable
internal fun Modifier.squish(touches: InteractionSource, to: Float = 0.92f): Modifier {
    val pressed by touches.collectIsPressedAsState()
    val scale = animateFloatAsState(
        if (pressed) to else 1f, spring(dampingRatio = 0.45f, stiffness = 520f), label = "squish"
    )
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

// ───────────────────────────── lens ─────────────────────────────

/** Where a piece of glass is and how far it's [lift]ed: 0 lying on the page, 1 held up under the finger. */
internal class Lens(val center: Offset, val half: Size, val lift: Float) {
    val topLeft get() = Offset(center.x - half.width, center.y - half.height)
    val size get() = Size(half.width * 2, half.height * 2)
    val corner get() = CornerRadius(minOf(half.width, half.height))
}

/** Room around a control that its glass can swell and cast a shadow into, without taking part in layout. */
internal fun Modifier.bleed(by: Dp): Modifier = layout { measurable, constraints ->
    val b = by.roundToPx()
    val placeable = measurable.measure(constraints.offset(2 * b, 2 * b))
    layout(placeable.width - 2 * b, placeable.height - 2 * b) { placeable.place(-b, -b) }
}

/**
 * Lays a capsule of glass over whatever this element draws, at [lens] (in this element's own
 * coordinates). What's under it bends towards the rim and splits slightly into colours, light catches
 * two opposite corners of the edge, and it casts a soft shadow. The more it's lifted, the stronger it
 * bends and magnifies. Read while drawing only, so moving it recomposes nothing.
 *
 * Needs Android 13; before that [drawThumb] gives the piece a plain edge and shadow instead.
 */
@Composable
internal fun Modifier.glassLens(glass: Glass, lens: Density.(Size) -> Lens): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return this
    val effect = remember { LensEffect() }
    return graphicsLayer { renderEffect = effect.of(lens(size), glass, this) }
}

/** The body of a glass piece, drawn under the lens: frosted while it lies still, clear when lifted. */
internal fun DrawScope.drawThumb(lens: Lens, color: Color, glass: Glass, clear: Float) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        for (i in 1..3) {
            val grow = i * 1.2.dp.toPx()
            drawRoundRect(
                glass.shadow.copy(alpha = glass.shadow.alpha * 0.16f),
                lens.topLeft - Offset(grow, grow - 1.dp.toPx()),
                Size(lens.size.width + 2 * grow, lens.size.height + 2 * grow),
                CornerRadius(lens.corner.x + grow),
            )
        }
    }
    val alpha = color.alpha * (1f + (clear - 1f) * lens.lift.coerceIn(0f, 1f))
    // Frosted a little thicker at the top and bottom than across the middle, as a lens is.
    drawRoundRect(
        Brush.verticalGradient(
            0f to color.copy(alpha = alpha),
            0.5f to color.copy(alpha = alpha * 0.82f),
            1f to color.copy(alpha = alpha),
            startY = lens.topLeft.y,
            endY = lens.topLeft.y + lens.size.height,
        ),
        lens.topLeft, lens.size, lens.corner,
    )
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        drawRoundRect(glass.edge, lens.topLeft, lens.size, lens.corner, style = Stroke(1.dp.toPx()))
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class LensEffect {
    private val shader = RuntimeShader(SOURCE)

    fun of(lens: Lens, glass: Glass, density: Density): androidx.compose.ui.graphics.RenderEffect = with(density) {
        val lift = lens.lift.coerceIn(0f, 1f)
        shader.setFloatUniform("box", lens.center.x, lens.center.y, lens.half.width, lens.half.height)
        shader.setFloatUniform("edge", (5.dp + 6.dp * lift).toPx())
        shader.setFloatUniform("bend", (1.dp + 8.dp * lift).toPx())
        shader.setFloatUniform("zoom", 1f + 0.10f * lift)
        shader.setFloatUniform("rim", glass.rim * (0.75f + 0.25f * lift))
        shader.setFloatUniform("line", 1.25.dp.toPx())
        shader.setFloatUniform("spread", (4.dp + 3.dp * lift).toPx())
        shader.setColorUniform("shade", glass.shadow.toArgb())
        RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }

    private companion object {
        const val SOURCE = """
            uniform shader content;
            uniform float4 box;     // centre, half size
            uniform float edge;     // how far in from the rim the glass curves
            uniform float bend;     // how far the rim pulls what's under it
            uniform float zoom;
            uniform float rim;
            uniform float line;
            uniform float spread;
            layout(color) uniform half4 shade;

            float away(float2 p) {
                float r = min(box.z, box.w);
                float2 q = abs(p) - box.zw + r;
                return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
            }

            half4 main(float2 xy) {
                float2 p = xy - box.xy;
                float d = away(p);

                // Outside it: the page, under a soft shadow that falls a little downwards.
                half4 out4 = content.eval(xy);
                float s = 1.0 - smoothstep(-spread, spread, away(p - float2(0.0, spread * 0.3)));
                s = s * s * shade.a;
                out4 = half4(shade.rgb, 1.0) * half(s) + out4 * half(1.0 - s);
                if (d > 1.0) return out4;

                // Inside it: flat in the middle, curving down towards the rim.
                float2 n = float2(away(p + float2(1.0, 0.0)) - away(p - float2(1.0, 0.0)),
                                  away(p + float2(0.0, 1.0)) - away(p - float2(0.0, 1.0)));
                n = n / max(length(n), 0.001);
                float t = clamp(1.0 + d / edge, 0.0, 1.0);
                float curve = 1.0 - sqrt(max(1.0 - t * t, 0.0));
                float2 base = box.xy + p / zoom;
                float2 pull = n * curve * bend;
                half4 c = content.eval(base - pull);
                c.r = content.eval(base - pull * 0.80).r;
                c.b = content.eval(base - pull * 1.20).b;
                c.a = max(c.a, max(c.r, max(c.g, c.b)));

                // Light along the rim, strongest at the corners facing it and facing away.
                float facing = dot(n, float2(-0.5, -0.86));
                float glint = smoothstep(-line, -line * 0.25, d) * (0.16 + 0.84 * facing * facing);
                float sheen = t * t * max(facing, 0.0) * 0.16;
                half h = half(clamp((glint + sheen) * rim, 0.0, 1.0));
                c = c * (1.0 - h) + half4(h);
                return mix(c, out4, half(smoothstep(-0.5, 0.5, d)));
            }
        """
    }
}
