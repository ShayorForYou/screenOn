package com.shayor.screenon.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs

internal val PillShape = RoundedCornerShape(50)

/** The front of a moving piece gets there first and its back catches up: in between it's stretched. */
private val FrontSpring = spring<Float>(dampingRatio = 0.74f, stiffness = 520f)
private val BackSpring = spring<Float>(dampingRatio = 0.86f, stiffness = 210f)

/** Room around the drops for one that's lifted, with its shadow and glow. */
private val DropRoom = 10.dp
private val DropGap = 8.dp
private val SwitchRoom = 8.dp

/**
 * A colour that fades between [onColor] and [offColor] when [on] changes. It animates the state,
 * not the colours, so a theme switch takes effect at once instead of every control fading on its
 * own timer.
 */
@Composable
internal fun stateColor(on: Boolean, onColor: Color, offColor: Color, durationMs: Int, label: String): Color {
    val t by animateFloatAsState(if (on) 1f else 0f, tween(durationMs), label = label)
    return lerp(offColor, onColor, t)
}

/**
 * Choices as a row of round drops of glass, the chosen one lit. Choosing another sends the light
 * across as liquid: it stretches out of one drop, narrows on the way, bends whatever it passes and
 * gathers in the next. Pressed, it swells and turns clear.
 */
@Composable
internal fun Drops(
    count: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    describe: @Composable (Int) -> String,
    modifier: Modifier = Modifier,
    onReselect: ((Int) -> Unit)? = null,
    content: @Composable (index: Int, tint: Color) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val glass = glass()
    val water = LocalWater.current
    val haptics = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val touches = remember(count) { List(count) { MutableInteractionSource() } }
    val pressed by touches[selected.coerceIn(0, count - 1)].collectIsPressedAsState()
    val front = animateFloatAsState(selected.toFloat(), FrontSpring, label = "dropFront")
    val back = animateFloatAsState(selected.toFloat(), BackSpring, label = "dropBack")
    val press = animateFloatAsState(
        if (pressed) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 420f), label = "dropPress"
    )
    val accent = colors.primary
    // On the light theme the lit drop is white glass on grey; on the dark one it's tinted.
    val light = colors.background.luminance() > 0.5f
    val fill = if (light) Color.White else glass.glow.copy(alpha = 0.34f)
    val chosen = if (light) accent else colors.onBackground

    fun Density.lens(size: Size): Lens {
        val room = DropRoom.toPx()
        val gap = DropGap.toPx()
        val wide = (size.width - 2 * room - gap * (count - 1)) / count
        val start = minOf(front.value, back.value)
        val end = maxOf(front.value, back.value)
        val stretch = (end - start).coerceIn(0f, 1f)
        val lift = maxOf(press.value, (stretch * 2.5f).coerceAtMost(1f))
        val middle = wide / 2 + (start + end) / 2 * (wide + gap)
        val grow = 3.5.dp.toPx() * lift
        return Lens(
            center = Offset(room + if (rtl) size.width - 2 * room - middle else middle, size.height / 2),
            half = Size((end - start) * (wide + gap) / 2 + wide / 2 + grow, wide / 2 * (1f - 0.24f * stretch) + grow),
            lift = lift * 0.85f,
        )
    }

    val place = remember { Place() }
    Row(
        modifier
            .fillMaxWidth()
            .selectableGroup()
            .place(place)
            .bleed(DropRoom)
            .glassLens(glass) { lens(it) }
            .drawBehind {
                val room = DropRoom.toPx()
                val gap = DropGap.toPx()
                val wide = (size.width - 2 * room - gap * (count - 1)) / count
                repeat(count) { i ->
                    val middle = Offset(room + wide / 2 + i * (wide + gap), size.height / 2)
                    drawCircle(glass.fill, wide / 2, middle)
                    drawCircle(glass.edge, wide / 2 - 0.5.dp.toPx(), middle, style = Stroke(1.dp.toPx()))
                }
                val lens = lens(size)
                for (i in 1..9) {
                    val grow = i * 1.dp.toPx()
                    drawRoundRect(
                        glass.glow.copy(alpha = 0.032f),
                        lens.topLeft - Offset(grow, grow),
                        Size(lens.size.width + 2 * grow, lens.size.height + 2 * grow),
                        CornerRadius(lens.corner.x + grow),
                    )
                }
                drawThumb(lens, fill, glass, clear = 0.55f)
            }
            .padding(DropRoom),
        horizontalArrangement = Arrangement.spacedBy(DropGap),
    ) {
        repeat(count) { i ->
            val isSelected = i == selected
            val tint = stateColor(isSelected, chosen, colors.onBackground.copy(alpha = 0.78f), 260, "dropFg")
            val description = describe(i)
            Box(
                Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .selectable(
                        selected = isSelected,
                        interactionSource = touches[i],
                        indication = LocalIndication.current,
                        role = Role.RadioButton,
                    ) {
                        val action = if (!isSelected) onSelect else onReselect
                        if (action != null) {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            val along = (i + 0.5f) / count
                            place.drop(water, Splash.Control, x = if (rtl) 1f - along else along)
                            action(i)
                        }
                    }
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                // The drop's own description says it in full.
                Box(Modifier.squish(touches[i]).clearAndSetSemantics {}) { content(i, tint) }
            }
        }
    }
}

/**
 * A switch: a recess that fills with light under a drop of glass. Crossing over, the drop stretches,
 * lifts and turns clear, and the light shows through it as it changes. Only the picture of one: what
 * it's in takes the touch.
 */
@Composable
internal fun Switch(on: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val glass = glass()
    val target = if (on) 1f else 0f
    val front = animateFloatAsState(target, FrontSpring, label = "switchFront")
    val back = animateFloatAsState(target, BackSpring, label = "switchBack")
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val light = colors.background.luminance() > 0.5f
    val trough = if (light) glass.well.copy(alpha = 0.14f) else glass.well.copy(alpha = 0.12f)
    val lit = if (light) glass.glow else glass.glow.copy(alpha = 0.72f)
    // A white knob is loud on a dark page while off, so there it rests in the muted ink.
    val knobOff = if (light) Color.White else colors.onSurfaceVariant

    fun Density.lens(size: Size): Lens {
        val inset = (SwitchRoom + 3.dp).toPx()
        val knob = 30.dp.toPx()
        val travel = size.width - 2 * inset - knob
        val apart = abs(front.value - back.value).coerceAtMost(1f)
        val middle = (front.value + back.value) / 2
        val lift = (apart * 3f).coerceAtMost(1f)
        return Lens(
            center = Offset(inset + knob / 2 + travel * (if (rtl) 1f - middle else middle), size.height / 2),
            half = Size(knob / 2 + (3.dp * lift + 4.dp * apart).toPx(), size.height / 2 - inset + 3.5.dp.toPx() * lift),
            lift = lift,
        )
    }

    Box(
        modifier
            .size(width = 56.dp, height = 30.dp)
            .bleed(SwitchRoom)
            .glassLens(glass) { lens(it) }
            .drawBehind {
                val v = back.value.coerceIn(0f, 1f)
                val room = SwitchRoom.toPx()
                val well = Size(size.width - 2 * room, size.height - 2 * room)
                val round = CornerRadius(well.height / 2)
                for (i in 1..6) {
                    val grow = i * 1.dp.toPx()
                    drawRoundRect(
                        glass.glow.copy(alpha = 0.035f * v),
                        Offset(room - grow, room - grow),
                        Size(well.width + 2 * grow, well.height + 2 * grow),
                        CornerRadius(round.x + grow),
                    )
                }
                drawRoundRect(lerp(trough, lit, v), Offset(room, room), well, round)
                drawRoundRect(glass.edge, Offset(room, room), well, round, style = Stroke(1.dp.toPx()), alpha = 0.7f)
                drawThumb(lens(size), lerp(knobOff, glass.knob, front.value.coerceIn(0f, 1f)), glass, clear = 0.18f)
            }
    )
}

/** A [Switch] that's a control of its own, with a comfortable touch area around it. */
@Composable
internal fun SwitchButton(on: Boolean, description: String, onClick: () -> Unit) {
    val water = LocalWater.current
    val haptics = LocalHapticFeedback.current
    val touches = remember { MutableInteractionSource() }
    val place = remember { Place() }
    Box(
        Modifier
            .size(width = 56.dp, height = 48.dp)
            .place(place)
            .toggleable(value = on, interactionSource = touches, indication = null, role = Role.Switch) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                place.drop(water, Splash.Control)
                onClick()
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Switch(on, Modifier.squish(touches, to = 0.94f))
    }
}
