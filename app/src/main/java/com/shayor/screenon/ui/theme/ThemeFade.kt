package com.shayor.screenon.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * A theme switch that spreads like a drop from where it was tapped, and costs almost nothing: the
 * screen as it is is captured once, the new theme is composed once, and a growing circle is cut out
 * of the captured image on top of it. Each frame only draws one image over the already-recorded
 * screen: no recomposition, no layout.
 */
class ThemeFade internal constructor(internal val layer: GraphicsLayer, private val scope: CoroutineScope) {
    internal var snapshot by mutableStateOf<ImageBitmap?>(null)
    internal var from = Offset.Zero
    internal val spread = Animatable(0f)
    internal val hole = Path()
    private var job: Job? = null

    /** Captures the screen, runs [change] (the theme switch), then opens the new one up from [at]. */
    fun run(at: Offset, change: () -> Unit) {
        job?.cancel()
        job = scope.launch {
            val old = runCatching { layer.toImageBitmap() }.getOrNull()
            from = at
            spread.snapTo(0f)
            snapshot = old
            change()
            if (old != null) spread.animateTo(1f, tween(720, easing = CubicBezierEasing(0.45f, 0f, 0.15f, 1f)))
            snapshot = null
        }
    }
}

@Composable
fun rememberThemeFade(): ThemeFade {
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    return remember(layer, scope) { ThemeFade(layer, scope) }
}

/**
 * Records the content into the fade's layer (so it can be captured) and, while a switch is running,
 * draws the outgoing screen around the circle it has opened, with light caught on the circle's edge.
 * The size of the circle is read here, in the draw phase only.
 */
fun Modifier.themeFade(fade: ThemeFade): Modifier = drawWithContent {
    fade.layer.record { this@drawWithContent.drawContent() }
    drawLayer(fade.layer)
    val old = fade.snapshot ?: return@drawWithContent
    val at = fade.from
    val far = hypot(maxOf(at.x, size.width - at.x), maxOf(at.y, size.height - at.y))
    val rim = 26.dp.toPx()
    val radius = (far + rim) * fade.spread.value
    fade.hole.rewind()
    fade.hole.addOval(Rect(at, radius))
    clipPath(fade.hole, ClipOp.Difference) { drawImage(old) }
    if (radius > rim) {
        val edge = 1f - rim / radius
        drawCircle(
            Brush.radialGradient(
                edge to GlowAqua.copy(alpha = 0f),
                edge + (1f - edge) * 0.8f to GlowAqua.copy(alpha = 0.28f),
                1f to Color.White.copy(alpha = 0.6f),
                center = at,
                radius = radius,
            ),
            radius,
            at,
        )
    }
}
