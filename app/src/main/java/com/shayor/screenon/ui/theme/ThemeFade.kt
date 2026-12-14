package com.shayor.screenon.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * A theme switch as a crossfade that costs almost nothing: the screen as it is is captured once,
 * the new theme is composed once, and the captured image fades out on top of it. While it fades,
 * each frame only blends one image over the already-recorded screen: no recomposition, no layout.
 */
class ThemeFade internal constructor(internal val layer: GraphicsLayer, private val scope: CoroutineScope) {
    internal var snapshot by mutableStateOf<ImageBitmap?>(null)
    internal val alpha = Animatable(0f)
    private var job: Job? = null

    /** Captures the screen, runs [change] (the theme switch), then fades the old screen away. */
    fun run(change: () -> Unit) {
        job?.cancel()
        job = scope.launch {
            snapshot = runCatching { layer.toImageBitmap() }.getOrNull()
            change()
            if (snapshot != null) {
                alpha.snapTo(1f)
                alpha.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
            }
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
 * Records the content into the fade's layer (so it can be captured) and draws the outgoing
 * screen over it while a switch is fading. The alpha is read here, in the draw phase only.
 */
fun Modifier.themeFade(fade: ThemeFade): Modifier = drawWithContent {
    fade.layer.record { this@drawWithContent.drawContent() }
    drawLayer(fade.layer)
    fade.snapshot?.let { drawImage(it, alpha = fade.alpha.value) }
}
