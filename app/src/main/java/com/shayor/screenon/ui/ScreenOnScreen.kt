package com.shayor.screenon.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.shayor.screenon.KeepAwake
import com.shayor.screenon.KeepAwake.Mode
import com.shayor.screenon.R
import com.shayor.screenon.ui.theme.GlassShade
import com.shayor.screenon.ui.theme.GlowAqua
import com.shayor.screenon.ui.theme.GlowSky
import com.shayor.screenon.ui.theme.KnobLit
import com.shayor.screenon.ui.theme.ThemeMode
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

// One small, quiet type scale. Size and space set the order, not weight: nothing is bolder than
// medium, and only the large figure is lighter than regular, where it stays easy to read.
private val PageTitle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp)
private val Figure = TextStyle(
    fontSize = 58.sp,
    fontWeight = FontWeight.Light,
    letterSpacing = (-1.5).sp,
    fontFeatureSettings = "tnum",
)
private val RowTitle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)
private val BodyText = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp, letterSpacing = 0.sp)
private val ActionText = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp)
private val SegmentText = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)
private val MetaText = TextStyle(
    fontSize = 12.sp,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.sp,
    fontFeatureSettings = "tnum",
)

private val CardShape = RoundedCornerShape(26.dp)
private val PillShape = RoundedCornerShape(50)

/** A quick start that settles gently: used wherever something grows, slides or spreads. */
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Side padding inside a card, and how far a row's touch area sits in from the card's edge. */
private val CardPad = 18.dp
private val RowInset = 6.dp
private val RowShape = RoundedCornerShape(20.dp)
private val IconSize = 22.dp
private val IconGap = 16.dp

/** The setting whose control is open. At most one, so the page stays short and easy to scan. */
private enum class Panel { NONE, DURATION, METHOD, DIM, BATTERY }

/**
 * One scrolling page in three parts: a dial to turn it on and off, the session length, and a list of settings. Each
 * setting is a single row (icon, name, current value) that opens its control underneath when
 * tapped. The theme button sits beside the title.
 *
 * The look is clear glass on a still page: one soft light behind it, thin translucent sheets, and
 * the accent kept for what is on or chosen.
 *
 * Kept smooth by doing the moving parts in the draw phase: animated values are read where they
 * are drawn, so a frame of animation redraws one small layer and recomposes nothing.
 */
@Composable
fun ScreenOnScreen(
    state: KeepAwake.State,
    onToggle: () -> Unit,
    onModeChange: (Mode) -> Unit,
    onDurationChange: (Int) -> Unit,
    onCustomDurationChange: (Int) -> Unit,
    onBatteryGuardChange: (Boolean) -> Unit,
    onBatteryLevelChange: (Int) -> Unit,
    onStartOnBootChange: (Boolean) -> Unit,
    onDimChange: (Boolean) -> Unit,
    onDimLevelChange: (Int) -> Unit,
    onDimPreview: (Int?) -> Unit,
    onGrant: () -> Unit,
    onPreciseTimer: () -> Unit,
    onExpire: () -> Unit,
    onAddTile: (() -> Unit)?,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var panel by rememberSaveable { mutableStateOf(Panel.NONE) }
    fun flip(p: Panel) {
        panel = if (panel == p) Panel.NONE else p
    }

    val touch = remember(colors.onBackground) { TouchWash(colors.onBackground.copy(alpha = 0.08f)) }
    CompositionLocalProvider(LocalIndication provides touch) {
        Column(
            Modifier
                .fillMaxSize()
                .pageBackdrop(colors.background)
                // Insets outside the scroll, so rows never slide under the status bar.
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
                Row(
                    Modifier.padding(start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.app_name),
                        style = PageTitle,
                        color = colors.onBackground,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    ThemeButton(themeMode, onThemeModeChange)
                }

                Hero(state = state, onToggle = onToggle, onExpire = onExpire)

                Text(
                    stringResource(R.string.duration_label),
                    style = BodyText,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 4.dp, top = 24.dp, bottom = 10.dp)
                        .semantics { heading() },
                )
                DurationPicker(
                    selected = state.duration,
                    custom = state.customDuration,
                    open = panel == Panel.DURATION,
                    onOpen = { panel = if (it) Panel.DURATION else Panel.NONE },
                    onSelect = onDurationChange,
                    onCustom = onCustomDurationChange,
                )
                Notice(
                    visible = state.mode == Mode.TIMEOUT && state.duration > 0 && !state.preciseTimer,
                    text = stringResource(R.string.notice_exact_timing),
                    onClick = onPreciseTimer,
                    modifier = Modifier.padding(top = 10.dp),
                )

                Spacer(Modifier.height(20.dp))
                Card {
                    MethodRow(state, panel == Panel.METHOD, { flip(Panel.METHOD) }, onModeChange, onGrant)
                    RowDivider()
                    DimRow(state, panel == Panel.DIM, { flip(Panel.DIM) }, onDimChange, onDimLevelChange, onDimPreview, onGrant)
                    RowDivider()
                    BatteryRow(state, panel == Panel.BATTERY, { flip(Panel.BATTERY) }, onBatteryGuardChange, onBatteryLevelChange)
                    RowDivider()
                    BootRow(state.startOnBoot, onStartOnBootChange)
                }

                // A one-off: it goes away once the tile is in Quick Settings.
                AnimatedVisibility(
                    visible = onAddTile != null && !state.tileAdded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        Card { TileRow { onAddTile?.invoke() } }
                    }
                }
            }
        }
    }
}

// ───────────────────────────── glass ─────────────────────────────

/**
 * The page behind everything: the base colour with a soft light falling from the top and a fainter
 * one at the bottom, so the glass has something to be clear against. Both are gradients built once
 * per size; they don't move or scroll, and cost nothing per frame.
 */
private fun Modifier.pageBackdrop(base: Color): Modifier = drawWithCache {
    val light = base.luminance() > 0.5f
    fun pool(color: Color, alpha: Float, x: Float, y: Float, radius: Float) = Brush.radialGradient(
        0f to color.copy(alpha = alpha),
        0.5f to color.copy(alpha = alpha * 0.4f),
        1f to color.copy(alpha = 0f),
        center = Offset(size.width * x, size.height * y),
        radius = size.width * radius,
    )
    val top = pool(GlowAqua, 0.13f, 0.5f, 0.02f, 1.15f)
    val bottom = pool(GlowSky, if (light) 0.07f else 0.10f, 0.1f, 1f, 1.1f)
    onDrawBehind {
        drawRect(base)
        drawRect(top)
        drawRect(bottom)
    }
}

/**
 * The materials the page is made of. [fill] is the sheet of glass a card is cut from and [edge] the
 * light catching its rim, brightest at the top. [well] is a shallow recess in it and [line] a
 * hairline across it. [thumb] is the small raised piece that moves: the knob of a slider or switch,
 * or what sits behind the chosen segment; [shadow] is what it casts.
 */
private class Glass(val fill: Color, val edge: Brush, val well: Color, val line: Color, val thumb: Color, val shadow: Color)

private val LightGlass = Glass(
    fill = Color.White.copy(alpha = 0.58f),
    edge = Brush.verticalGradient(listOf(Color.White, Color.White.copy(alpha = 0.45f))),
    well = GlassShade.copy(alpha = 0.06f),
    line = GlassShade.copy(alpha = 0.07f),
    thumb = Color.White,
    shadow = GlassShade.copy(alpha = 0.22f),
)
private val DarkGlass = Glass(
    fill = Color.White.copy(alpha = 0.045f),
    edge = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.04f))),
    well = Color.White.copy(alpha = 0.06f),
    line = Color.White.copy(alpha = 0.06f),
    thumb = Color.White.copy(alpha = 0.13f),
    shadow = Color.Black.copy(alpha = 0.45f),
)

@Composable
private fun glass(): Glass =
    if (MaterialTheme.colorScheme.background.luminance() > 0.5f) LightGlass else DarkGlass

/** A round knob resting on the glass: a soft shadow just below it, then the knob itself. */
private fun DrawScope.drawKnob(center: Offset, radius: Float, color: Color, shadow: Color) {
    val under = center + Offset(0f, radius * 0.16f)
    val spread = radius * 1.45f
    drawCircle(
        Brush.radialGradient(0.55f to shadow, 1f to shadow.copy(alpha = 0f), center = under, radius = spread),
        radius = spread,
        center = under,
    )
    drawCircle(color, radius, center)
}

/**
 * How everything answers a touch: the whole shape lightens softly under the finger and fades again
 * when it lifts. It takes the place of Material's ripple, whose spreading, grainy splash is too busy
 * for glass. A quick tap still gets to full strength first, so it's never missed. Keyboard focus
 * shows the same way.
 */
private data class TouchWash(private val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = Node(interactionSource, color)

    private class Node(private val source: InteractionSource, private val color: Color) : Modifier.Node(), DrawModifierNode {
        private val shown = Animatable(0f)

        override fun onAttach() {
            coroutineScope.launch {
                source.interactions.collectLatest { touch ->
                    when (touch) {
                        is PressInteraction.Press, is FocusInteraction.Focus -> shown.animateTo(1f, tween(90))
                        is PressInteraction.Release -> {
                            shown.animateTo(1f, tween(70))
                            shown.animateTo(0f, tween(320))
                        }
                        is PressInteraction.Cancel, is FocusInteraction.Unfocus -> shown.animateTo(0f, tween(200))
                    }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            if (shown.value > 0f) drawRect(color, alpha = shown.value)
        }
    }
}

// ───────────────────────────── building blocks ─────────────────────────────

/** A thin sheet of glass that groups related rows. */
@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    val glass = glass()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(glass.fill)
            .border(1.dp, glass.edge, CardShape)
            .padding(vertical = 4.dp),
        content = content,
    )
}

/** Hairline between rows of a card, starting where the row text does. */
@Composable
private fun RowDivider() {
    Box(
        Modifier
            .padding(start = CardPad + IconSize + IconGap, end = CardPad)
            .fillMaxWidth()
            .height(1.dp)
            .background(glass().line)
    )
}

/**
 * A colour that fades between [onColor] and [offColor] when [on] changes. It animates the state,
 * not the colours, so a theme switch takes effect at once instead of every control fading on its
 * own timer.
 */
@Composable
private fun stateColor(on: Boolean, onColor: Color, offColor: Color, durationMs: Int, label: String): Color {
    val t by animateFloatAsState(if (on) 1f else 0f, tween(durationMs), label = label)
    return lerp(offColor, onColor, t)
}

/** One settings row: a line icon that takes the accent while its setting is on, a name with an optional line under it, and whatever sits at the end. */
@Composable
private fun SettingRow(
    icon: Int,
    title: String,
    subtitle: String? = null,
    lit: Boolean = true,
    interaction: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            // The touch area sits inside the card with corners that follow the card's own.
            .padding(horizontal = RowInset, vertical = 2.dp)
            .clip(RowShape)
            .then(interaction)
            .heightIn(min = 52.dp)
            .padding(horizontal = CardPad - RowInset, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = stateColor(lit, colors.primary, colors.onSurfaceVariant, 260, "rowIcon"),
            modifier = Modifier.size(IconSize),
        )
        Spacer(Modifier.width(IconGap))
        Column(Modifier.weight(1f)) {
            Text(title, style = RowTitle, color = colors.onBackground)
            if (subtitle != null) {
                Text(subtitle, style = BodyText, color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 1.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}

/**
 * A settings row that shows its current [value] and opens its control underneath when tapped.
 * [notice] sits between the two and stays visible while closed, for something the setting needs.
 */
@Composable
private fun ExpandableRow(
    icon: Int,
    title: String,
    value: String,
    lit: Boolean,
    open: Boolean,
    onToggle: () -> Unit,
    notice: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(240), label = "chevron")
    Column {
        SettingRow(
            icon = icon,
            title = title,
            lit = lit,
            interaction = Modifier
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { stateDescription = value },
        ) {
            AnimatedContent(
                targetState = value,
                transitionSpec = { fadeIn(tween(200, 60)) togetherWith fadeOut(tween(120)) },
                label = "rowValue",
            ) { v ->
                Text(v, style = BodyText, color = colors.onSurfaceVariant)
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                painterResource(R.drawable.ic_chevron),
                contentDescription = null,
                tint = colors.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = turn },
            )
        }
        notice()
        Reveal(open) {
            Column(
                Modifier.padding(start = CardPad, end = CardPad, top = 4.dp, bottom = 16.dp),
                content = content,
            )
        }
    }
}

/** Unfolds without overshoot and eases to rest, however far it has to go. */
private val RevealSpring = spring<IntSize>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 420f,
    visibilityThreshold = IntSize.VisibilityThreshold,
)

/** Opens a control underneath its row. */
@Composable
private fun Reveal(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220, 70)) + expandVertically(RevealSpring),
        exit = fadeOut(tween(120)) + shrinkVertically(RevealSpring),
    ) {
        content()
    }
}

/**
 * Something a setting needs before it can work fully, shown with that setting: a quiet strip with
 * a short reason and an "Allow" action. The whole strip is the touch target.
 */
@Composable
private fun Notice(visible: Boolean, text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val action = stringResource(R.string.action_allow)
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Row(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(glass().well)
                .clickable(role = Role.Button, onClickLabel = action, onClick = onClick)
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, style = BodyText, color = colors.onBackground, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Text(action, style = ActionText, color = colors.primary)
        }
    }
}

// ───────────────────────────── on and off ─────────────────────────────

/**
 * Current time, re-read only when something visible changes: the next tick of the dial
 * (1/60 of the session) or the next whole minute of the headline, whichever comes first. Nothing
 * ticks without a timer. When time is up, [onExpire] lets the app end the session even if its
 * alarm is running late. Out of sight it stops altogether, and catches up on return.
 */
@Composable
private fun rememberCountdownClock(startedAt: Long?, endsAt: Long?, onExpire: () -> Unit): Long {
    val expire by rememberUpdatedState(onExpire)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val now by produceState(System.currentTimeMillis(), startedAt, endsAt, lifecycle) {
        if (endsAt == null) return@produceState
        val step = ((endsAt - (startedAt ?: endsAt)) / 60).coerceIn(1_000L, 60_000L)
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = System.currentTimeMillis()
                val left = endsAt - value
                if (left <= 0L) {
                    expire()
                    break
                }
                delay(left % step + 50L)
            }
        }
    }
    return now
}

@Composable
private fun remainingLabel(leftMs: Long): String {
    val minutes = ((leftMs + 59_999L) / 60_000L).toInt()
    return when {
        minutes < 60 -> stringResource(R.string.left_min, minutes)
        minutes % 60 == 0 -> stringResource(R.string.left_hr, minutes / 60)
        else -> stringResource(R.string.left_hr_min, minutes / 60, minutes % 60)
    }
}

/** The dial: its size, and the fine ticks around it. */
private val DialSize = 236.dp
private const val DIAL_TICKS = 60

/**
 * The top of the page answers "is it on, and for how long?" and is itself the one main action: a
 * dial of fine ticks with the answer in the middle, and a line under it saying what happens next.
 * Tapping anywhere in it turns it on or off.
 *
 * The countdown is read here rather than by the screen, so a tick recomposes this part only.
 */
@Composable
private fun Hero(state: KeepAwake.State, onToggle: () -> Unit, onExpire: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val on = state.active
    val now = rememberCountdownClock(state.startedAt, state.endsAt, onExpire)
    val leftMs = state.endsAt?.takeIf { on }?.let { (it - now).coerceAtLeast(0L) }
    val remaining = when {
        !on -> 0f
        leftMs != null && state.startedAt != null && state.endsAt != null ->
            (leftMs.toFloat() / (state.endsAt - state.startedAt).coerceAtLeast(1L)).coerceIn(0f, 1f)
        else -> 1f
    }
    val minutes = leftMs?.let { ((it + 59_999L) / 60_000L).toInt() }
    val figure = when {
        !on -> stringResource(R.string.dial_off)
        minutes == null -> stringResource(R.string.dial_on)
        minutes < 60 -> "$minutes"
        minutes % 60 == 0 -> "${minutes / 60}"
        else -> "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}"
    }
    val caption = when {
        !on -> stringResource(R.string.dial_tap)
        minutes == null -> stringResource(R.string.dial_no_timer)
        minutes < 60 -> stringResource(R.string.dial_min_left)
        else -> stringResource(R.string.dial_hr_left)
    }
    val status = statusText(state)
    val label = stringResource(R.string.tile_label)
    val spoken = if (leftMs != null) remainingLabel(leftMs) else figure

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(
        if (pressed) 0.97f else 1f, spring(dampingRatio = 0.75f, stiffness = 500f), label = "press"
    )
    // No ripple: the dial gives a little under the finger, and its ticks are the answer.
    Column(
        Modifier
            .fillMaxWidth()
            .toggleable(
                value = on,
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
            ) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onToggle()
            }
            .clearAndSetSemantics {
                contentDescription = label
                stateDescription = "$spoken. $status"
                role = Role.Switch
                toggleableState = ToggleableState(on)
                onClick { onToggle(); true }
            }
            .padding(top = 16.dp, bottom = 4.dp)
            .graphicsLayer {
                scaleX = press.value
                scaleY = press.value
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Dial(remaining) {
            AnimatedContent(
                targetState = figure to caption,
                transitionSpec = {
                    (fadeIn(tween(280, 80)) + scaleIn(tween(360, 80, Emphasized), initialScale = 0.94f)) togetherWith
                        fadeOut(tween(140)) using SizeTransform(clip = false)
                },
                contentAlignment = Alignment.Center,
                label = "figure",
            ) { (big, small) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText(
                        big,
                        style = Figure.copy(color = if (on) colors.onBackground else colors.onSurfaceVariant),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = Figure.fontSize, stepSize = 1.sp),
                    )
                    Text(small, style = BodyText, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        AnimatedContent(
            targetState = status,
            transitionSpec = { fadeIn(tween(300, 120)) togetherWith fadeOut(tween(150)) },
            label = "status",
        ) { text ->
            Text(
                text,
                style = BodyText,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * A ring of fine ticks, lit clockwise from the top for [remaining] of the way: all of them without a
 * timer, none while off. Turning on sweeps them alight and turning off sweeps them back; in between
 * they go out one at a time. Drawn from an animated value read only while drawing.
 */
@Composable
private fun Dial(remaining: Float, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val lit = animateFloatAsState(remaining, tween(900, easing = Emphasized), label = "dial")
    val accent = colors.primary
    val rest = colors.onBackground.copy(alpha = 0.16f)
    Box(
        Modifier
            .size(DialSize)
            .drawBehind {
                val outer = size.minDimension / 2 - 1.dp.toPx()
                val top = Offset(center.x, center.y - outer)
                val long = 13.dp.toPx()
                val short = 9.dp.toPx()
                val thick = 1.75.dp.toPx()
                val reach = lit.value * DIAL_TICKS
                for (k in 0 until DIAL_TICKS) {
                    // A tick fades and grows in as the sweep passes it.
                    val v = (reach - k).coerceIn(0f, 1f)
                    val length = short + (long - short) * v
                    rotate(k * 360f / DIAL_TICKS) {
                        drawLine(lerp(rest, accent, v), top, top + Offset(0f, length), thick, StrokeCap.Round)
                    }
                }
            }
            .padding(34.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** The line under the dial, with what it can't say: when it ends and what the timeout goes back to. */
@Composable
private fun statusText(state: KeepAwake.State): String {
    val context = LocalContext.current
    val until = state.endsAt?.let { KeepAwake.formatClock(context, it) }
    val back = state.restoreTimeout?.let { KeepAwake.formatTimeout(context, it) }
    return when {
        !state.active -> stringResource(R.string.hint_off)
        until != null && back != null -> stringResource(R.string.hint_on_timeout_timed, until, back)
        until != null -> stringResource(R.string.hint_on_service_timed, until)
        back != null -> stringResource(R.string.hint_on_timeout, back)
        else -> stringResource(R.string.hint_on_service)
    }
}

// ───────────────────────────── session length ─────────────────────────────

/** Slot key for the user's own length at the end of the choices. */
private const val CUSTOM = -1

/** Where the custom slider starts before the user has set a length of their own. */
private const val DEFAULT_CUSTOM = 45

/**
 * Session length as one slim strip; ∞ is shown as the app's glyph. The last one is the user's own
 * length: "Custom" until one is set, then that length. Tapping it opens a slider underneath (tap
 * again, or pick a preset, to close it).
 */
@Composable
private fun DurationPicker(
    selected: Int,
    custom: Int?,
    open: Boolean,
    onOpen: (Boolean) -> Unit,
    onSelect: (Int) -> Unit,
    onCustom: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    // Step index under the finger while the slider is held; the last segment follows it live.
    var dragStep by remember { mutableStateOf<Int?>(null) }
    val steps = KeepAwake.CUSTOM_STEPS
    val shown = dragStep?.let { steps[it] } ?: custom
    val key = if (selected in KeepAwake.DURATIONS) selected else CUSTOM

    Column(Modifier.fillMaxWidth()) {
        val options = KeepAwake.DURATIONS + CUSTOM
        Segmented(
            count = options.size,
            selected = options.indexOf(if (open) CUSTOM else key),
            onSelect = { i ->
                val option = options[i]
                if (option == CUSTOM) {
                    onOpen(true)
                    // A length already set is picked straight away; a first one waits for the slider.
                    if (custom != null) onSelect(custom)
                } else {
                    if (open) onOpen(false)
                    onSelect(option)
                }
            },
            onReselect = { i -> if (options[i] == CUSTOM) onOpen(!open) },
            describe = { i ->
                when (val option = options[i]) {
                    CUSTOM -> custom?.let { stringResource(R.string.duration_custom_set, lengthLong(it)) }
                        ?: stringResource(R.string.duration_custom)
                    0 -> stringResource(R.string.duration_forever)
                    else -> lengthLong(option)
                }
            },
        ) { i, tint ->
            when (val option = options[i]) {
                0 -> Icon(
                    painterResource(R.drawable.ic_screen_on),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
                CUSTOM -> SegmentLabel(shown?.let { lengthShort(it) } ?: stringResource(R.string.duration_custom_short), tint)
                else -> SegmentLabel(lengthShort(option), tint)
            }
        }

        Reveal(open) {
            val start = (custom ?: DEFAULT_CUSTOM).let { c -> steps.indexOfFirst { it >= c }.coerceAtLeast(0) }
            val index = dragStep ?: start
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 4.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(lengthShort(steps.first()), style = MetaText, color = colors.onSurfaceVariant)
                Ruler(
                    value = index / (steps.size - 1f),
                    onChange = { f ->
                        val i = (f * (steps.size - 1)).roundToInt()
                        if (i != dragStep) {
                            if (dragStep != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            dragStep = i
                        }
                    },
                    onFinish = {
                        dragStep?.let { onCustom(steps[it]) }
                        dragStep = null
                    },
                    description = stringResource(R.string.duration_custom),
                    stateText = lengthLong(steps[index]),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                )
                Text(lengthShort(steps.last()), style = MetaText, color = colors.onSurfaceVariant)
            }
        }
    }
}

/** "15 min", "3 hr", "1h 45m": short enough for a segment. */
@Composable
private fun lengthShort(minutes: Int): String = when {
    minutes < 60 -> stringResource(R.string.duration_min_short, minutes)
    minutes % 60 == 0 -> stringResource(R.string.duration_hr_short, minutes / 60)
    else -> stringResource(R.string.duration_hr_min_short, minutes / 60, minutes % 60)
}

/** "1 hour 45 minutes", for screen readers. */
@Composable
private fun lengthLong(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return listOfNotNull(
        h.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.hours, it, it) },
        m.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.minutes, it, it) },
    ).joinToString(" ")
}

// ───────────────────────────── settings rows ─────────────────────────────

/** How the screen is kept on: a two-way switch, with a line saying what the chosen method does. */
@Composable
private fun MethodRow(
    state: KeepAwake.State,
    open: Boolean,
    onToggle: () -> Unit,
    onChange: (Mode) -> Unit,
    onGrant: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val mode = state.mode
    ExpandableRow(
        icon = R.drawable.ic_swap,
        title = stringResource(R.string.method_label),
        value = stringResource(if (mode == Mode.TIMEOUT) R.string.mode_timeout else R.string.mode_service),
        lit = true,
        open = open,
        onToggle = onToggle,
        notice = {
            Notice(
                visible = mode == Mode.TIMEOUT && !state.canWriteSettings,
                text = stringResource(R.string.notice_access_timeout),
                onClick = onGrant,
                modifier = Modifier.padding(start = CardPad, end = CardPad, bottom = 14.dp),
            )
        },
    ) {
        Segmented(
            count = Mode.entries.size,
            selected = Mode.entries.indexOf(mode),
            onSelect = { onChange(Mode.entries[it]) },
            describe = { stringResource(if (Mode.entries[it] == Mode.TIMEOUT) R.string.mode_timeout else R.string.mode_service) },
        ) { i, tint ->
            SegmentLabel(
                stringResource(if (Mode.entries[i] == Mode.TIMEOUT) R.string.mode_timeout else R.string.mode_service), tint
            )
        }
        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn(tween(220, 60)) togetherWith fadeOut(tween(120)) },
            label = "methodDesc",
        ) { m ->
            Text(
                stringResource(if (m == Mode.TIMEOUT) R.string.mode_timeout_desc else R.string.mode_service_desc),
                style = BodyText,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

/**
 * Dimming on a ruler: Off at its start, then every level up to the top one, with a stop at
 * each ten. The row above it shows the value. While it is held this screen shows the level under the
 * finger, so it can be judged before it's kept.
 */
@Composable
private fun DimRow(
    state: KeepAwake.State,
    open: Boolean,
    onToggle: () -> Unit,
    onDimChange: (Boolean) -> Unit,
    onDimLevelChange: (Int) -> Unit,
    onDimPreview: (Int?) -> Unit,
    onGrant: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val max = KeepAwake.MAX_DIM_LEVEL
    // 0 is Off; anything above it is the level itself.
    val saved = if (!state.dim) 0 else state.dimLevel.coerceIn(1, max)
    val held = remember { mutableStateOf<Int?>(null) }
    val level = held.value ?: saved
    val value = if (level == 0) stringResource(R.string.value_off) else stringResource(R.string.dim_value, level)

    ExpandableRow(
        icon = R.drawable.ic_dim,
        title = stringResource(R.string.dim_label),
        value = value,
        lit = level > 0,
        open = open,
        onToggle = onToggle,
        notice = {
            Notice(
                visible = state.dim && !state.canWriteSettings,
                text = stringResource(R.string.notice_access_dim),
                onClick = onGrant,
                modifier = Modifier.padding(start = CardPad, end = CardPad, bottom = 14.dp),
            )
        },
    ) {
        LevelSlider(
            level = level,
            max = max,
            held = held,
            onHeld = { l -> onDimPreview(l?.takeIf { it > 0 }) },
            onPick = { l ->
                if (l == 0) {
                    onDimChange(false)
                } else if (l != saved) {
                    onDimLevelChange(l)
                    if (!state.dim) onDimChange(true)
                }
            },
            onOff = { onDimChange(!state.dim) },
            offDescription = stringResource(R.string.dim_off),
            description = stringResource(R.string.dim_label),
            stateText = value,
        )
        Text(
            stringResource(R.string.dim_hint),
            style = BodyText,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

/**
 * A percentage from Off up to [max] on a ruler with a stop at each ten, and a pill beside it that is
 * Off in one tap ([onOff]; tapped again, it brings the last level back). [held] is the level under
 * the finger, or null: the caller's, so its row can follow it live, and read as a state, since a tap
 * sets and finishes it before anything recomposes. [onPick] gets the final level, 0 for off.
 */
@Composable
private fun LevelSlider(
    level: Int,
    max: Int,
    held: MutableState<Int?>,
    onPick: (Int) -> Unit,
    onOff: () -> Unit,
    offDescription: String,
    description: String,
    stateText: String,
    onHeld: (Int?) -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        OffPill(off = level == 0, description = offDescription, onClick = onOff)
        Spacer(Modifier.width(16.dp))
        Ruler(
            value = level / max.toFloat(),
            stops = max / 10,
            onChange = { f ->
                val l = (f * max).roundToInt()
                if (l != held.value) {
                    // One firm tap at each stop, and nothing in between to blur it. A quick
                    // swipe can jump right over a stop, which counts as passing it.
                    val from = held.value ?: l
                    val passed = l / 10 != from / 10 && from % 10 != 0
                    if (l % 10 == 0 || passed || abs(l - from) > 10) {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                    }
                    held.value = l
                    onHeld(l)
                }
            },
            onFinish = {
                val l = held.value
                held.value = null
                onHeld(null)
                if (l != null) onPick(l)
            },
            description = description,
            stateText = stateText,
            modifier = Modifier.weight(1f),
        )
    }
}

/** "Off" beside a slider: a small pill, raised and in the accent while it's the choice. */
@Composable
private fun OffPill(off: Boolean, description: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val glass = glass()
    val haptics = LocalHapticFeedback.current
    val touches = remember { MutableInteractionSource() }
    Box(
        Modifier
            .height(48.dp)
            .toggleable(value = off, interactionSource = touches, indication = null, role = Role.Checkbox) {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .clip(PillShape)
                .background(stateColor(off, glass.thumb, glass.well, 200, "offFill"))
                .indication(touches, LocalIndication.current)
                .border(1.dp, glass.line, PillShape)
                .padding(horizontal = 14.dp, vertical = 7.dp)
                .clearAndSetSemantics {},
        ) {
            SegmentLabel(stringResource(R.string.value_off), stateColor(off, colors.primary, colors.onSurfaceVariant, 200, "offFg"))
        }
    }
}

/**
 * Battery guard on the same slider as dimming: Off, then every level up to the top one. A line
 * under it says what the guard does at that level, or that it's off.
 */
@Composable
private fun BatteryRow(
    state: KeepAwake.State,
    open: Boolean,
    onToggle: () -> Unit,
    onBatteryGuardChange: (Boolean) -> Unit,
    onBatteryLevelChange: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val max = KeepAwake.MAX_BATTERY_LEVEL
    // 0 is Off; anything above it is the level itself.
    val saved = if (!state.batteryGuard) 0 else state.batteryLevel.coerceIn(1, max)
    val held = remember { mutableStateOf<Int?>(null) }
    val level = held.value ?: saved
    val value = if (level == 0) stringResource(R.string.value_off) else stringResource(R.string.dim_value, level)

    ExpandableRow(
        icon = R.drawable.ic_battery,
        title = stringResource(R.string.battery_label),
        value = value,
        lit = level > 0,
        open = open,
        onToggle = onToggle,
    ) {
        LevelSlider(
            level = level,
            max = max,
            held = held,
            onPick = { l ->
                if (l == 0) {
                    onBatteryGuardChange(false)
                } else if (l != saved) {
                    onBatteryLevelChange(l)
                    if (!state.batteryGuard) onBatteryGuardChange(true)
                }
            },
            onOff = { onBatteryGuardChange(!state.batteryGuard) },
            offDescription = stringResource(R.string.battery_off),
            description = stringResource(R.string.battery_label),
            stateText = value,
        )
        Text(
            if (level == 0) stringResource(R.string.battery_desc_off) else stringResource(R.string.battery_desc_on, level),
            style = BodyText,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

/** Start at boot: what it does in a line, and a switch; the whole row toggles it. */
@Composable
private fun BootRow(on: Boolean, onChange: (Boolean) -> Unit) {
    val haptics = LocalHapticFeedback.current
    SettingRow(
        icon = R.drawable.ic_power,
        title = stringResource(R.string.boot_label),
        subtitle = stringResource(R.string.boot_desc),
        lit = on,
        interaction = Modifier.toggleable(value = on, role = Role.Switch) {
            haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            onChange(it)
        },
    ) {
        Switch(on)
    }
}

/** A one-off shortcut: put the tile in Quick Settings. Goes away once the tile is there. */
@Composable
private fun TileRow(onAdd: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(R.string.add_tile)
    SettingRow(
        icon = R.drawable.ic_add,
        title = stringResource(R.string.tile_row_label),
        subtitle = stringResource(R.string.tile_row_desc),
        interaction = Modifier.clickable(role = Role.Button, onClickLabel = label, onClick = onAdd),
    ) {
        Text(
            stringResource(R.string.action_add),
            style = ActionText,
            color = colors.primary,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/**
 * The theme, as one plain icon beside the title. It shows the current choice (sun, half disc
 * or moon) and each tap moves to the next: light, automatic, dark.
 */
@Composable
private fun ThemeButton(mode: ThemeMode, onChange: (ThemeMode) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val options = ThemeMode.entries
    val current = stringResource(
        when (mode) {
            ThemeMode.LIGHT -> R.string.theme_light
            ThemeMode.AUTO -> R.string.theme_auto
            ThemeMode.DARK -> R.string.theme_dark
        }
    )
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.theme_switch)) {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onChange(options[(options.indexOf(mode) + 1) % options.size])
            }
            .semantics { contentDescription = current },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                (fadeIn(tween(220, 60)) + scaleIn(tween(260, 60, Emphasized), initialScale = 0.6f)) togetherWith
                    (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.6f))
            },
            label = "themeIcon",
        ) { m ->
            Icon(
                painterResource(
                    when (m) {
                        ThemeMode.LIGHT -> R.drawable.ic_theme_light
                        ThemeMode.AUTO -> R.drawable.ic_theme_auto
                        ThemeMode.DARK -> R.drawable.ic_theme_dark
                    }
                ),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

// ───────────────────────────── controls ─────────────────────────────

/**
 * Options side by side in a shallow recess, with a small sheet of glass that glides behind the
 * chosen one. Used for the session length and the method. The text is the
 * size a segment can hold, and shrinks rather than wraps.
 */
@Composable
private fun Segmented(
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
    val haptics = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val pos = animateFloatAsState(
        selected.toFloat(), spring(dampingRatio = 0.86f, stiffness = 420f), label = "segment"
    )
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .selectableGroup()
            .drawBehind {
                drawRoundRect(glass.well, cornerRadius = CornerRadius(size.height / 2))
                val inset = 4.dp.toPx()
                val segment = (size.width - 2 * inset) / count
                val at = if (rtl) count - 1 - pos.value else pos.value
                val topLeft = Offset(inset + segment * at, inset)
                val thumb = Size(segment, size.height - 2 * inset)
                val corner = CornerRadius(thumb.height / 2)
                // A hairline of shade around it keeps a white thumb visible on a white sheet.
                drawRoundRect(glass.line, topLeft, thumb, corner, style = Stroke(1.5.dp.toPx()))
                drawRoundRect(glass.thumb, topLeft, thumb, corner)
            }
            .padding(horizontal = 4.dp),
    ) {
        repeat(count) { i ->
            val isSelected = i == selected
            val tint = stateColor(isSelected, colors.primary, colors.onSurfaceVariant, 220, "segmentFg")
            val description = describe(i)
            val touches = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .selectable(
                        selected = isSelected,
                        interactionSource = touches,
                        indication = null,
                        role = Role.RadioButton,
                    ) {
                        val action = if (!isSelected) onSelect else onReselect
                        if (action != null) {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            action(i)
                        }
                    }
                    .semantics { contentDescription = description }
                    // The touch shows in the shape of the thumb, not of the taller touch area.
                    .padding(vertical = 4.dp)
                    .clip(PillShape)
                    .indication(touches, LocalIndication.current)
                    .padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                // The segment's own description says it in full.
                Box(Modifier.clearAndSetSemantics {}) { content(i, tint) }
            }
        }
    }
}

/** A segment's text: one line, smaller if it has to be. */
@Composable
private fun SegmentLabel(text: String, tint: Color) {
    BasicText(
        text,
        style = SegmentText.copy(color = tint),
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = SegmentText.fontSize, stepSize = 0.5.sp),
    )
}

/** A switch: a small recess that fills with the accent, with a round knob gliding across. */
@Composable
private fun Switch(on: Boolean) {
    val colors = MaterialTheme.colorScheme
    val glass = glass()
    val t = animateFloatAsState(
        if (on) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 500f), label = "switch"
    )
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Softened on the dark theme, where the full accent would be the loudest thing on the page.
    val light = colors.background.luminance() > 0.5f
    val accent = if (light) colors.primary else lerp(colors.background, colors.primary, 0.58f)
    val trough = colors.outline
    // A white knob is loud on a dark page while off, so there it rests in the muted ink.
    val knobOff = if (light) Color.White else colors.onSurfaceVariant
    val knobOn = if (light) Color.White else KnobLit
    Box(
        Modifier
            .size(width = 44.dp, height = 26.dp)
            .drawBehind {
                val v = t.value.coerceIn(0f, 1f)
                val h = size.height
                drawRoundRect(lerp(trough, accent, v), cornerRadius = CornerRadius(h / 2))
                val travel = (size.width - h) * (if (rtl) 1f - t.value else t.value)
                drawKnob(Offset(h / 2 + travel, h / 2), h / 2 - 3.dp.toPx(), lerp(knobOff, knobOn, v), glass.shadow.copy(alpha = 0.16f))
            }
    )
}

/** Ticks on a ruler: between two stops when it has them, or altogether when it doesn't. */
private const val TICKS_PER_STOP = 5
private const val PLAIN_TICKS = 42

/** How far the finger travels to either side of a stop while the slider holds still on it. */
private val StopHold = 8.dp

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

/**
 * A slider as a ruler of fine ticks, like the dial at the top of the page: lit up to the chosen
 * point, where they rise in a small wave that follows the finger. With [stops], that many evenly
 * spaced points after the start are stops: marked with longer ticks, the slider holds on each until
 * the finger has moved clearly past it, and the marker thickens there. The start is "off".
 *
 * Follows the finger once it moves sideways (so vertical swipes still scroll the page), jumps on a
 * tap, and calls [onFinish] on release. The notification shows the same ruler.
 */
@Composable
private fun Ruler(
    value: Float,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit,
    description: String,
    stateText: String,
    modifier: Modifier = Modifier,
    stops: Int = 0,
) {
    val colors = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val at = animateFloatAsState(value, spring(dampingRatio = 0.9f, stiffness = 500f), label = "ruler")
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onFinish)
    var held by remember { mutableStateOf(false) }
    val swell = animateFloatAsState(if (held) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 400f), label = "swell")
    val accent = colors.primary
    val rest = colors.onBackground.copy(alpha = 0.20f)
    val restStop = colors.onBackground.copy(alpha = 0.42f)
    val count = if (stops > 0) stops * TICKS_PER_STOP else PLAIN_TICKS
    val onStop = stops > 0 && value > 0f && abs(value * stops - (value * stops).roundToInt()) < 0.001f
    val caught = animateFloatAsState(if (onStop) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 700f), label = "caught")

    Canvas(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .pointerInput(rtl, stops) {
                fun at(x: Float): Float {
                    val f = (x / size.width).coerceIn(0f, 1f)
                    val along = if (rtl) 1f - f else f
                    if (stops == 0) return along
                    val hold = (StopHold.toPx() * stops / size.width).coerceAtMost(0.3f)
                    return withStops(along, stops, hold)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> c.consume() }
                    if (slop != null) {
                        held = true
                        change(at(slop.position.x))
                        horizontalDrag(slop.id) {
                            change(at(it.position.x))
                            it.consume()
                        }
                        held = false
                        finish()
                    } else {
                        val up = currentEvent.changes.firstOrNull { it.id == down.id }
                        if (up != null && !up.pressed &&
                            (up.position - down.position).getDistance() < viewConfiguration.touchSlop
                        ) {
                            change(at(up.position.x))
                            finish()
                        }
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
    ) {
        val thick = 1.75.dp.toPx()
        val from = thick / 2
        val gap = (size.width - thick) / count
        val here = at.value * count
        val minor = 10.dp.toPx()
        val major = 20.dp.toPx()
        val crest = (12.dp + 6.dp * swell.value).toPx()
        for (k in 0..count) {
            val away = k - here
            // How near the chosen point is: 1 on it, gone a few ticks away.
            val near = exp(-away * away / 8f)
            val isStop = stops > 0 && k % TICKS_PER_STOP == 0
            val tall = (if (isStop) major else minor) + crest * near
            // The stop it rests on thickens, with a small spring as it catches.
            val wide = if (isStop && abs(away) < 0.5f) thick * (1f + caught.value.coerceAtLeast(0f)) else thick
            val lit = (here - k + 1f).coerceIn(0f, 1f) * (at.value * count).coerceIn(0f, 1f)
            val x = from + gap * (if (rtl) count - k else k)
            drawLine(
                lerp(if (isStop) restStop else rest, accent, lit),
                Offset(x, (size.height - tall) / 2),
                Offset(x, (size.height + tall) / 2),
                wide,
                StrokeCap.Round,
            )
        }
    }
}
