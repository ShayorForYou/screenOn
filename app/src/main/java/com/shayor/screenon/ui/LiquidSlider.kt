package com.shayor.screenon.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/** How far the finger travels to either side of a stop while the slider holds still on it. */
private val StopHold = 8.dp

/** From each end of the tube to the middle of the knob when it's as far as it goes. */
private val KnobReach = 20.dp

/** Room around the slider for a lifted knob and its shadow. */
private val KnobRoom = 8.dp

/**
 * Where a finger at [f] (0..1) puts a slider with [stops] even steps: held on a stop while within
 * [hold] of it (as a share of a step), and covering the rest of the step in the room between. So
 * each stop can be felt, and everything between two stops can still be reached.
 */
private fun withStops(f: Float, stops: Int, hold: Float): Float {
    val at = f * stops
    val stop = at.roundToInt()
    val away = at - stop
    val past = (abs(away) - hold).coerceAtLeast(0f) / (0.5f - hold) * 0.5f
    return (stop + if (away < 0f) -past else past) / stops
}

/** A swell running both ways along the tube from [from]; [t] goes from 0 to 1 as it spreads and dies. */
private class Swell(val from: Float, val t: Float, val reach: Float, val width: Float, val height: Float) {
    fun at(x: Float): Float {
        if (t >= 1f) return 0f
        val u = (abs(x - from) - reach * t) / width
        return height * (1f - t) * exp(-u * u)
    }
}

/**
 * The outline of the tube: a capsule of half-height [half] from [left] to [right], swollen wherever
 * [swell] is passing.
 */
private fun Path.tube(left: Float, right: Float, middle: Float, half: Float, swell: Swell) {
    rewind()
    val cap = 8
    val along = 56
    val count = cap + along + cap
    fun x(i: Int): Float = when {
        i <= cap -> left + half * (1f - cos(i * PI.toFloat() / 2 / cap))
        i >= cap + along -> right - half * (1f - cos((count - i) * PI.toFloat() / 2 / cap))
        else -> left + half + (right - left - 2 * half) * (i - cap) / along
    }
    fun tall(x: Float): Float {
        val inward = (minOf(x - left, right - x) / half).coerceIn(0f, 1f)
        return (half + swell.at(x)) * sqrt(1f - (1f - inward) * (1f - inward))
    }
    moveTo(left, middle)
    for (i in 1..count) x(i).let { lineTo(it, middle - tall(it)) }
    for (i in count - 1 downTo 0) x(i).let { lineTo(it, middle + tall(it)) }
    close()
}

/**
 * A slider made of liquid and glass: a slim tube that fills with light up to a knob of glass. The
 * knob lies frosted while it rests. Touched, it lifts and turns clear, so the tube can be seen bending
 * through it, and it stretches with the speed it's dragged at.
 *
 * With [stops], that many evenly spaced points after the start are stops, marked with a dot in the
 * tube: the slider holds on each until the finger has moved clearly past it, and arriving on one
 * sends a swell along the tube that lifts the dots as it passes. The start is "off".
 *
 * Follows the finger once it moves sideways (so vertical swipes still scroll the page), jumps on a
 * tap, and calls [onFinish] on release. The notification shows the same slider.
 */
@Composable
internal fun LiquidSlider(
    value: Float,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit,
    description: String,
    stateText: String,
    modifier: Modifier = Modifier,
    stops: Int = 0,
) {
    val colors = MaterialTheme.colorScheme
    val glass = glass()
    val water = LocalWater.current
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onFinish)
    val current by rememberUpdatedState(value)

    // The knob leads and the liquid's pull lags behind it: the gap between the two is what stretches it.
    val lead = animateFloatAsState(value, spring(dampingRatio = 0.78f, stiffness = 700f), label = "lead")
    val trail = animateFloatAsState(value, spring(dampingRatio = 0.9f, stiffness = 190f), label = "trail")
    var touched by remember { mutableStateOf(false) }
    val lift = animateFloatAsState(
        if (touched) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 420f), label = "lift"
    )

    val swell = remember { Animatable(1f) }
    var swellFrom by remember { mutableFloatStateOf(0f) }
    var swelling by remember { mutableStateOf<Job?>(null) }
    fun sendSwell(from: Float) {
        swelling?.cancel()
        swelling = scope.launch {
            swellFrom = from
            swell.snapTo(0f)
            swell.animateTo(1f, tween(800, easing = LinearEasing))
        }
    }
    val stop = if (stops == 0) -1 else (value * stops).roundToInt().takeIf { abs(value * stops - it) < 0.001f } ?: -1
    val stopNow by rememberUpdatedState(stop)
    LaunchedEffect(stops) {
        snapshotFlow { stopNow }.drop(1).filter { it >= 0 }.collect { sendSwell(it / stops.toFloat()) }
    }

    val accent = colors.primary
    val dim = colors.onBackground.copy(alpha = 0.30f)
    val tube = remember { Path() }
    val place = remember { Place() }

    fun Density.lens(size: Size): Lens {
        val reach = (KnobRoom + KnobReach).toPx()
        val run = size.width - 2 * reach
        val along = lead.value
        val x = reach + run * (if (rtl) 1f - along else along)
        val up = lift.value
        val pulled = (abs(lead.value - trail.value) * run / 34.dp.toPx()).coerceAtMost(1f)
        // Moving on its own (a tap, or a change made elsewhere) lifts it a little too.
        val raised = maxOf(up, pulled * 0.8f)
        return Lens(
            center = Offset(x, size.height / 2),
            half = Size(
                (17.dp + 6.dp * up + 8.dp * pulled).toPx(),
                (12.dp + 6.dp * up - 2.5.dp * pulled).toPx(),
            ),
            lift = raised,
        )
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .place(place)
            .pointerInput(rtl, stops) {
                val reach = KnobReach.toPx()
                fun at(x: Float): Float {
                    val run = size.width - 2 * reach
                    val f = ((x - reach) / run).coerceIn(0f, 1f)
                    val along = if (rtl) 1f - f else f
                    if (stops == 0) return along
                    return withStops(along, stops, (StopHold.toPx() * stops / run).coerceAtMost(0.3f))
                }
                fun done() {
                    val run = size.width - 2 * reach
                    val along = current.let { if (rtl) 1f - it else it }
                    if (stops == 0) sendSwell(current)
                    place.drop(water, Splash.Control, x = (reach + run * along) / size.width)
                    finish()
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    touched = true
                    try {
                        val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> c.consume() }
                        if (slop != null) {
                            change(at(slop.position.x))
                            horizontalDrag(slop.id) {
                                change(at(it.position.x))
                                it.consume()
                            }
                            done()
                        } else {
                            val up = currentEvent.changes.firstOrNull { it.id == down.id }
                            if (up != null && !up.pressed &&
                                (up.position - down.position).getDistance() < viewConfiguration.touchSlop
                            ) {
                                change(at(up.position.x))
                                done()
                            }
                        }
                    } finally {
                        touched = false
                    }
                }
            }
            .semantics(mergeDescendants = true) {
                contentDescription = description
                stateDescription = stateText
                progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
                setProgress { v ->
                    change(v.coerceIn(0f, 1f))
                    finish()
                    true
                }
            }
            .bleed(KnobRoom)
            .glassLens(glass) { lens(it) }
            .drawBehind {
                val lens = lens(size)
                val room = KnobRoom.toPx()
                val middle = size.height / 2
                val half = (4.dp + 1.5.dp * lift.value).toPx()
                val left = room
                val right = size.width - room
                val run = size.width - 2 * (KnobRoom + KnobReach).toPx()
                fun x(along: Float) = (KnobRoom + KnobReach).toPx() + run * (if (rtl) 1f - along else along)
                val wave = Swell(x(swellFrom), swell.value, 120.dp.toPx(), 13.dp.toPx(), 4.5.dp.toPx())
                tube.tube(left, right, middle, half, wave)
                drawPath(tube, glass.well)

                // Off is empty: the light fades in over the first step.
                val full = (lead.value * 12f).coerceIn(0f, 1f)
                val from = if (rtl) lens.center.x else left
                val to = if (rtl) right else lens.center.x
                if (full > 0f) {
                    for (i in 1..4) {
                        val grow = half + i * (1.6.dp + 1.0.dp * lift.value).toPx()
                        drawRoundRect(
                            accent.copy(alpha = 0.055f * full),
                            Offset(from - grow + half, middle - grow),
                            Size(to - from + 2 * (grow - half), grow * 2),
                            CornerRadius(grow),
                        )
                    }
                    clipRect(left = from, right = to) {
                        val start = if (rtl) right else left
                        val end = lens.center.x
                        drawPath(
                            tube,
                            Brush.horizontalGradient(
                                0f to accent.copy(alpha = 0.35f), 1f to accent, startX = start, endX = end,
                            ),
                            alpha = full,
                        )
                    }
                    // The liquid ends in a round front, which shows through the knob when it's clear.
                    drawArc(
                        accent, if (rtl) 90f else -90f, 180f, true,
                        Offset(lens.center.x - half, middle - half), Size(half * 2, half * 2), alpha = full,
                    )
                }
                // The tube's own shine, along its top edge.
                drawPath(
                    tube,
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.5f * glass.rim),
                        0.6f to Color.White.copy(alpha = 0f),
                        startY = middle - half,
                        endY = middle + half,
                    ),
                    style = Stroke(0.75.dp.toPx()),
                )
                for (k in 1..stops) {
                    val at = x(k / stops.toFloat())
                    val passed = (lead.value * stops - k + 0.5f).coerceIn(0f, 1f)
                    drawCircle(
                        lerp(dim, colors.onPrimary.copy(alpha = 0.7f), passed),
                        1.5.dp.toPx() + wave.at(at) * 0.4f,
                        Offset(at, middle),
                    )
                }
                drawThumb(lens, glass.knob, glass, clear = 0.10f)
            }
    )
}
