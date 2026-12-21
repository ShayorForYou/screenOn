package com.shayor.screenon.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.shayor.screenon.KeepAwake
import com.shayor.screenon.KeepAwake.Mode
import com.shayor.screenon.R
import com.shayor.screenon.ui.theme.GlowAqua
import com.shayor.screenon.ui.theme.GlowSky
import com.shayor.screenon.ui.theme.Outfit
import com.shayor.screenon.ui.theme.ThemeMode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Outfit throughout, light where it's large: size and space set the order, not weight.
private fun type(size: Float, weight: FontWeight, line: Float = size * 1.3f, spacing: Float = 0f) = TextStyle(
    fontFamily = Outfit,
    fontSize = size.sp,
    fontWeight = weight,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
)

private val Wordmark = type(15f, FontWeight.Medium, spacing = 0.2f)
private val Headline = type(31f, FontWeight.Light, line = 37f, spacing = -0.4f)
private val Lead = type(15f, FontWeight.Normal, line = 21f)
private val Figure = type(76f, FontWeight.Light, spacing = -2f)
private val Level = type(25f, FontWeight.Light, line = 30f, spacing = -0.3f)
private val TileTitle = type(17f, FontWeight.Medium, line = 22f)
private val TileState = type(23f, FontWeight.Light, line = 28f, spacing = -0.2f)
private val BodyText = type(13.5f, FontWeight.Normal, line = 18.5f)
private val ActionText = type(14f, FontWeight.Medium)
private val MetaText = type(12f, FontWeight.Normal)

private val TileShape = RoundedCornerShape(32.dp)

/** A quick start that settles gently: used wherever something grows, slides or spreads. */
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private val TilePad = 18.dp
private val TileGap = 12.dp

/**
 * One scrolling page. A headline says what the screen will do, and under it a drop of glass holds the
 * time that's left and turns it on and off. Then the session length, as a row of small drops, and the
 * how it's kept on under it, and the other settings as tiles: each with its switch in the corner, and its
 * slider where it has a level.
 * Nothing opens or folds except the slider for a custom length.
 *
 * The look is liquid glass: pools of soft light behind thin clear sheets, drops of glass for
 * whatever moves, and the accent kept for what is on or chosen. The page itself is water: a change
 * sends a ripple across it. Everything comes to rest, and at rest nothing is redrawn.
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
    onThemeModeChange: (ThemeMode, from: Offset) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var customOpen by rememberSaveable { mutableStateOf(false) }

    // How alive the page is: it comes up as the screen turns on, breathes a few times and then rests.
    val energy = remember { Animatable(0f) }
    LaunchedEffect(state.active) {
        if (state.active) {
            energy.animateTo(1f, tween(900, easing = Emphasized))
            repeat(3) {
                energy.animateTo(0.6f, tween(1900, easing = FastOutSlowInEasing))
                energy.animateTo(1f, tween(1900, easing = FastOutSlowInEasing))
            }
        } else {
            energy.animateTo(0f, tween(700, easing = Emphasized))
        }
    }
    var arrived by rememberSaveable { mutableStateOf(false) }
    val arrival = remember { Animatable(if (arrived) 1f else 0f) }
    LaunchedEffect(Unit) {
        arrived = true
        arrival.animateTo(1f, tween(ARRIVAL_MS, easing = LinearEasing))
    }
    val time = { arrival.value }

    val water = rememberWater()
    val touch = remember(colors.onBackground) { TouchLight(colors.onBackground.copy(alpha = 0.10f)) }
    CompositionLocalProvider(LocalIndication provides touch, LocalWater provides water) {
        Column(
            Modifier
                .fillMaxSize()
                .water(water)
                .pageBackdrop(colors.background) { energy.value }
                // Insets outside the scroll, so rows never slide under the status bar.
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
                Row(
                    Modifier.arrive(0, time).padding(start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.app_name),
                        style = Wordmark,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    ThemeButton(themeMode, onThemeModeChange)
                }
                StatusHeadline(state, Modifier.arrive(1, time).padding(start = 4.dp, end = 4.dp, top = 10.dp))

                Hero(state, { energy.value }, onToggle, onExpire, Modifier.arrive(2, time))

                Text(
                    stringResource(R.string.duration_label),
                    style = TileTitle,
                    color = colors.onBackground,
                    modifier = Modifier
                        .arrive(3, time)
                        .padding(start = 4.dp, top = 14.dp, bottom = 12.dp)
                        .semantics { heading() },
                )
                DurationPicker(
                    selected = state.duration,
                    custom = state.customDuration,
                    open = customOpen,
                    onOpen = { customOpen = it },
                    onSelect = onDurationChange,
                    onCustom = onCustomDurationChange,
                    modifier = Modifier.arrive(4, time),
                )
                Notice(
                    visible = state.mode == Mode.TIMEOUT && state.duration > 0 && !state.preciseTimer,
                    text = stringResource(R.string.notice_exact_timing),
                    onClick = onPreciseTimer,
                    modifier = Modifier.padding(top = TileGap),
                )

                Spacer(Modifier.height(18.dp))
                // Both as tall as the taller one.
                Row(Modifier.arrive(5, time).height(IntrinsicSize.Min)) {
                    MethodTile(state.mode, state.active, onModeChange, Modifier.weight(1f).fillMaxHeight())
                    Spacer(Modifier.width(TileGap))
                    BootTile(state.startOnBoot, onStartOnBootChange, Modifier.weight(1f).fillMaxHeight())
                }
                Notice(
                    visible = state.mode == Mode.TIMEOUT && !state.canWriteSettings,
                    text = stringResource(R.string.notice_access_timeout),
                    onClick = onGrant,
                    modifier = Modifier.padding(top = TileGap),
                )
                Spacer(Modifier.height(TileGap))
                DimTile(state, onDimChange, onDimLevelChange, onDimPreview, onGrant, Modifier.arrive(6, time))
                Spacer(Modifier.height(TileGap))
                BatteryTile(state, onBatteryGuardChange, onBatteryLevelChange, Modifier.arrive(7, time))

                // A one-off: it goes away once the tile is in Quick Settings.
                AnimatedVisibility(
                    visible = onAddTile != null && !state.tileAdded,
                    enter = fadeIn() + expandVertically(RevealSpring),
                    exit = fadeOut() + shrinkVertically(RevealSpring),
                ) {
                    AddTilePill(Modifier.padding(top = TileGap)) { onAddTile?.invoke() }
                }
            }
        }
    }
}

// ───────────────────────────── glass ─────────────────────────────

/**
 * The page behind everything: the base colour with pools of soft light behind the glass, so it has
 * something to be clear against. The one behind the dial brightens with [energy] as the screen is
 * kept on. The gradients are built once per size and only their strength changes.
 */
private fun Modifier.pageBackdrop(base: Color, energy: () -> Float): Modifier = drawWithCache {
    val light = base.luminance() > 0.5f
    fun pool(color: Color, alpha: Float, x: Float, y: Float, radius: Float) = Brush.radialGradient(
        0f to color.copy(alpha = alpha),
        0.5f to color.copy(alpha = alpha * 0.4f),
        1f to color.copy(alpha = 0f),
        center = Offset(size.width * x, size.height * y),
        radius = size.width * radius,
    )
    val top = pool(GlowAqua, if (light) 0.16f else 0.13f, 0.5f, 0.02f, 1.15f)
    val lit = pool(GlowAqua, if (light) 0.30f else 0.20f, 0.5f, 0.26f, 0.85f)
    val side = pool(GlowSky, if (light) 0.12f else 0.11f, 1.05f, 0.55f, 0.8f)
    val bottom = pool(GlowSky, if (light) 0.10f else 0.12f, 0.1f, 1f, 1.1f)
    onDrawBehind {
        drawRect(base)
        drawRect(top)
        drawRect(side)
        drawRect(bottom)
        val on = energy()
        if (on > 0f) drawRect(lit, alpha = on.coerceAtMost(1f))
    }
}

/**
 * The page's arrival, once per launch: each part in turn rises into place and settles. [order] is its
 * place in the queue and [time] runs from 0 to 1 over the whole of it.
 */
private fun Modifier.arrive(order: Int, time: () -> Float): Modifier = graphicsLayer {
    val t = ((time() * ARRIVAL_MS - order * 70f) / 620f).coerceIn(0f, 1f)
    if (t < 1f) {
        val eased = Emphasized.transform(t)
        alpha = (t * 2f).coerceAtMost(1f)
        translationY = 36.dp.toPx() * (1f - eased)
        scaleX = 0.95f + 0.05f * eased
        scaleY = scaleX
    }
}

private const val ARRIVAL_MS = 1300

// ───────────────────────────── building blocks ─────────────────────────────

/**
 * A sheet of glass that holds one setting. While the setting is on ([lit]) the accent glows in from
 * the corner its icon sits in.
 */
@Composable
private fun Tile(
    lit: Boolean,
    modifier: Modifier = Modifier,
    interaction: Modifier = Modifier,
    strength: Float = 0.16f,
    bottom: Dp = TilePad,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = glass()
    val accent = glass.glow
    val glow = animateFloatAsState(if (lit) 1f else 0f, tween(520, easing = Emphasized), label = "tileGlow")
    Column(
        modifier
            .fillMaxWidth()
            .clip(TileShape)
            .background(glass.fill)
            .drawWithCache {
                val from = Offset(TilePad.toPx() + 21.dp.toPx(), TilePad.toPx() + 21.dp.toPx())
                val light = Brush.radialGradient(
                    0f to accent.copy(alpha = strength * 1.5f),
                    0.45f to accent.copy(alpha = strength * 0.6f),
                    1f to accent.copy(alpha = strength * 0.15f),
                    center = from,
                    radius = size.maxDimension,
                )
                onDrawBehind { drawRect(light, alpha = glow.value) }
            }
            .then(interaction)
            .border(1.dp, glass.edge, TileShape)
            .padding(start = TilePad, end = TilePad, top = TilePad, bottom = bottom),
        content = content,
    )
}

/** A setting's icon in a small round piece of glass, which lights up and hops when the setting turns on or off. */
@Composable
private fun Badge(icon: Int, lit: Boolean, turn: () -> Float = { 0f }) {
    val colors = MaterialTheme.colorScheme
    val glass = glass()
    val hop = remember { Animatable(1f) }
    var was by remember { mutableStateOf(lit) }
    LaunchedEffect(lit) {
        if (was == lit) return@LaunchedEffect
        was = lit
        hop.snapTo(if (lit) 0.6f else 0.85f)
        hop.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = 380f))
    }
    Box(
        Modifier
            .size(42.dp)
            .graphicsLayer {
                scaleX = hop.value
                scaleY = hop.value
            }
            .clip(CircleShape)
            .background(stateColor(lit, glass.glow.copy(alpha = 0.24f), glass.well, 300, "badgeFill"))
            .border(1.dp, glass.edge, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = stateColor(lit, colors.primary, colors.onSurfaceVariant, 300, "badgeIcon"),
            modifier = Modifier
                .size(21.dp)
                .graphicsLayer { rotationZ = turn() },
        )
    }
}

/** A word that rolls over to the next one. Numbers among them change in place, so they can follow a slider. */
@Composable
private fun RollingText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = text,
        contentKey = { if (it.any(Char::isDigit)) "" else it },
        transitionSpec = {
            (fadeIn(tween(240, 60)) + slideInVertically(RollSpring) { it / 2 }) togetherWith
                (fadeOut(tween(140)) + slideOutVertically(RollSpring) { -it / 2 }) using SizeTransform(clip = false)
        },
        label = "rolling",
        modifier = modifier,
    ) { Text(it, style = style, color = color) }
}

/** Unfolds like something soft: quick, with a small give at the end. */
private val RevealSpring = spring<IntSize>(
    dampingRatio = 0.78f,
    stiffness = 340f,
    visibilityThreshold = IntSize.VisibilityThreshold,
)
private val RollSpring = spring<IntOffset>(
    dampingRatio = 0.72f,
    stiffness = 380f,
    visibilityThreshold = IntOffset.VisibilityThreshold,
)

/** Opens a control underneath its row. */
@Composable
private fun Reveal(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260, 60)) + expandVertically(RevealSpring) + scaleIn(tween(420, easing = Emphasized), initialScale = 0.94f),
        exit = fadeOut(tween(140)) + shrinkVertically(RevealSpring) + scaleOut(tween(260), targetScale = 0.96f),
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

/**
 * What the screen will do, in words: the answer large, and what comes after it in a quieter line.
 */
@Composable
private fun StatusHeadline(state: KeepAwake.State, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val until = state.endsAt?.let { KeepAwake.formatClock(context, it) }
    val back = state.restoreTimeout?.let { KeepAwake.formatTimeout(context, it) }
    val head = when {
        !state.active -> stringResource(R.string.head_off)
        until != null -> stringResource(R.string.head_until, until)
        else -> stringResource(R.string.head_on)
    }
    val lead = when {
        !state.active -> stringResource(R.string.lead_off)
        back != null -> stringResource(R.string.lead_back, back)
        else -> stringResource(R.string.lead_sleeps)
    }
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() }) {
        for ((text, style, color) in listOf(
            Triple(head, Headline, colors.onBackground), Triple(lead, Lead, colors.onSurfaceVariant),
        )) {
            AnimatedContent(
                targetState = text,
                transitionSpec = {
                    (fadeIn(tween(340, 120)) + slideInVertically(RollSpring) { it / 2 }) togetherWith
                        (fadeOut(tween(160)) + slideOutVertically(RollSpring) { -it / 3 }) using SizeTransform(clip = false)
                },
                label = "headline",
            ) { Text(it, style = style, color = color, modifier = Modifier.padding(top = 3.dp)) }
        }
    }
}

/**
 * The drop answers "is it on, and for how long?" and is itself the one main action: tapping anywhere
 * around it turns the screen on or off.
 *
 * The countdown is read here rather than by the screen, so a tick recomposes this part only.
 */
@Composable
private fun Hero(
    state: KeepAwake.State,
    energy: () -> Float,
    onToggle: () -> Unit,
    onExpire: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
    val label = stringResource(R.string.tile_label)
    val spoken = if (leftMs != null) remainingLabel(leftMs) else figure

    val water = LocalWater.current
    val page = remember { Place() }
    val disc = remember { Place() }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(
        if (pressed) 1f else 0f, spring(dampingRatio = 0.42f, stiffness = 420f), label = "press"
    )
    // Turning on or off sends a ripple across the page: from the finger, or from the dial when the
    // change came from elsewhere (the tile, the notification, the timer running out).
    var touchedAt by remember { mutableStateOf<Offset?>(null) }
    LaunchedEffect(interaction) {
        interaction.interactions.collect { if (it is PressInteraction.Press) touchedAt = it.pressPosition }
    }
    var was by remember { mutableStateOf(on) }
    LaunchedEffect(on) {
        if (was == on) return@LaunchedEffect
        was = on
        val from = touchedAt
        touchedAt = null
        if (from != null) water?.drop(page.at, from, Splash.Page) else disc.drop(water, Splash.Page)
    }
    Column(
        modifier
            .fillMaxWidth()
            .place(page)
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
                stateDescription = spoken
                role = Role.Switch
                toggleableState = ToggleableState(on)
                onClick { onToggle(); true }
            }
            .padding(top = 12.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Shaken by whatever changes the session, and by a finger.
        Orb(remaining, listOf(on, state.endsAt, pressed), energy, { press.value }, Modifier.place(disc)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Words swap whole; a number keeps its place and only its digits roll.
                val numeric = figure.any(Char::isDigit)
                AnimatedContent(
                    targetState = figure,
                    contentKey = { if (it.any(Char::isDigit)) "" else it },
                    transitionSpec = {
                        (fadeIn(tween(300, 90)) + scaleIn(spring(dampingRatio = 0.6f, stiffness = 260f), initialScale = 0.7f)) togetherWith
                            (fadeOut(tween(150)) + scaleOut(tween(220), targetScale = 1.18f)) using SizeTransform(clip = false)
                    },
                    contentAlignment = Alignment.Center,
                    label = "figure",
                ) { text ->
                    val color = stateColor(on, colors.onBackground, colors.onSurfaceVariant, 300, "figure")
                    // Sized to the dial rather than by the font setting, which could push it out of it.
                    val style = Figure.copy(color = color, fontSize = with(LocalDensity.current) { 74.dp.toSp() }, lineHeight = TextUnit.Unspecified)
                    if (numeric && text.any(Char::isDigit)) {
                        // "1:45" is long for the drop, so it's set a little smaller.
                        RollingNumber(text, if (text.length > 3) style.copy(fontSize = style.fontSize * 0.8f) else style)
                    } else {
                        BasicText(text, style = style)
                    }
                }
                AnimatedContent(
                    targetState = caption,
                    transitionSpec = {
                        (fadeIn(tween(260, 120)) + slideInVertically(RollSpring) { it / 2 }) togetherWith
                            fadeOut(tween(120)) using SizeTransform(clip = false)
                    },
                    contentAlignment = Alignment.Center,
                    label = "caption",
                ) { text ->
                    Text(text, style = Lead, color = colors.onBackground.copy(alpha = 0.72f), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** A number whose digits each roll over on their own as they change, like a counter. */
@Composable
private fun RollingNumber(text: String, style: TextStyle) {
    Row {
        text.forEachIndexed { i, digit ->
            // Counted from the right, so the minutes stay the minutes when a digit comes or goes.
            key(text.length - i) {
                AnimatedContent(
                    targetState = digit,
                    transitionSpec = {
                        (fadeIn(tween(240)) + slideInVertically(RollSpring) { -it / 2 }) togetherWith
                            (fadeOut(tween(160)) + slideOutVertically(RollSpring) { it / 2 }) using SizeTransform(clip = false)
                    },
                    label = "digit",
                ) { BasicText(it.toString(), style = style) }
            }
        }
    }
}

// ───────────────────────────── session length ─────────────────────────────

/** Slot key for the user's own length at the end of the choices. */
private const val CUSTOM = -1

/** Where the custom slider starts before the user has set a length of their own. */
private const val DEFAULT_CUSTOM = 45

/**
 * Session length as a row of drops, one for each choice; ∞ is shown as the app's glyph. The last one
 * is the user's own length: a plus until one is set, then that length. Tapping it opens a slider
 * underneath (tap again, or pick a preset, to close it).
 */
@Composable
private fun DurationPicker(
    selected: Int,
    custom: Int?,
    open: Boolean,
    onOpen: (Boolean) -> Unit,
    onSelect: (Int) -> Unit,
    onCustom: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    // Step index under the finger while the slider is held; the last segment follows it live.
    var dragStep by remember { mutableStateOf<Int?>(null) }
    val steps = KeepAwake.CUSTOM_STEPS
    val shown = dragStep?.let { steps[it] } ?: custom
    val key = if (selected in KeepAwake.DURATIONS) selected else CUSTOM

    Column(modifier.fillMaxWidth()) {
        val options = KeepAwake.DURATIONS + CUSTOM
        Drops(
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
                    modifier = Modifier.size(24.dp),
                )
                CUSTOM -> if (shown != null) DropLength(shown, tint) else Icon(
                    painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
                else -> DropLength(option, tint)
            }
        }

        Reveal(open) {
            val start = (custom ?: DEFAULT_CUSTOM).let { c -> steps.indexOfFirst { it >= c }.coerceAtLeast(0) }
            val index = dragStep ?: start
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 4.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(lengthShort(steps.first()), style = MetaText, color = colors.onSurfaceVariant)
                LiquidSlider(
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

/** A length inside a drop: the number, and its unit small underneath. Sized to the drop, not by the font setting. */
@Composable
private fun DropLength(minutes: Int, tint: Color) {
    val number = when {
        minutes < 60 -> "$minutes"
        minutes % 60 == 0 -> "${minutes / 60}"
        else -> "${minutes / 60}:${minutes % 60}"
    }
    with(LocalDensity.current) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(number, style = type(19f, FontWeight.Normal).copy(color = tint, fontSize = 19.dp.toSp(), lineHeight = 20.dp.toSp()))
            BasicText(
                stringResource(if (minutes < 60) R.string.unit_min else R.string.unit_hr),
                style = MetaText.copy(color = tint.copy(alpha = tint.alpha * 0.8f), fontSize = 11.dp.toSp(), lineHeight = 12.dp.toSp()),
            )
        }
    }
}

/** "15 min", "3 hr", "1h 45m": for the ends of the slider. */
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

// ───────────────────────────── settings ─────────────────────────────

/**
 * A setting with a level: its icon, name and what it does, with its switch in the corner, and under
 * them the slider across the whole tile with the level at its end. The switch brings the last level
 * back.
 */
@Composable
private fun LevelTile(
    icon: Int,
    title: String,
    text: String,
    value: String,
    on: Boolean,
    switchDescription: String,
    onSwitch: () -> Unit,
    modifier: Modifier = Modifier,
    notice: @Composable () -> Unit = {},
    slider: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    // The slider brings room of its own under it.
    Tile(on, modifier, bottom = 8.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Badge(icon, on)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = TileTitle, color = colors.onBackground)
                Text(text, style = BodyText, color = colors.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            SwitchButton(on, switchDescription, onSwitch)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { slider() }
            // As wide as the widest level, so the slider keeps its length. The slider says it to screen readers.
            Box(Modifier.widthIn(min = 62.dp).clearAndSetSemantics {}, contentAlignment = Alignment.CenterEnd) {
                RollingText(value, Level, stateColor(on, colors.onBackground, colors.onSurfaceVariant, 260, "level"))
            }
        }
        notice()
    }
}

/**
 * Dimming: Off at the start of the slider, then every level up to the top one, with a stop at each
 * ten. While it is held this screen shows the level under the finger, so it can be judged before
 * it's kept.
 */
@Composable
private fun DimTile(
    state: KeepAwake.State,
    onDimChange: (Boolean) -> Unit,
    onDimLevelChange: (Int) -> Unit,
    onDimPreview: (Int?) -> Unit,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val max = KeepAwake.MAX_DIM_LEVEL
    // 0 is Off; anything above it is the level itself.
    val saved = if (!state.dim) 0 else state.dimLevel.coerceIn(1, max)
    val held = remember { mutableStateOf<Int?>(null) }
    val level = held.value ?: saved
    val value = if (level == 0) stringResource(R.string.value_off) else stringResource(R.string.dim_value, level)

    LevelTile(
        icon = R.drawable.ic_dim,
        title = stringResource(R.string.dim_label),
        text = stringResource(R.string.dim_hint),
        value = value,
        on = level > 0,
        switchDescription = stringResource(R.string.dim_label),
        onSwitch = { onDimChange(!state.dim) },
        modifier = modifier,
        notice = {
            Notice(
                visible = state.dim && !state.canWriteSettings,
                text = stringResource(R.string.notice_access_dim),
                onClick = onGrant,
                modifier = Modifier.padding(top = 10.dp),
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
            description = stringResource(R.string.dim_label),
            stateText = value,
        )
    }
}

/** Battery guard, on the same tile as dimming: Off, then every level up to the top one. */
@Composable
private fun BatteryTile(
    state: KeepAwake.State,
    onBatteryGuardChange: (Boolean) -> Unit,
    onBatteryLevelChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val max = KeepAwake.MAX_BATTERY_LEVEL
    // 0 is Off; anything above it is the level itself.
    val saved = if (!state.batteryGuard) 0 else state.batteryLevel.coerceIn(1, max)
    val held = remember { mutableStateOf<Int?>(null) }
    val level = held.value ?: saved
    val value = if (level == 0) stringResource(R.string.value_off) else stringResource(R.string.dim_value, level)

    LevelTile(
        icon = R.drawable.ic_battery,
        title = stringResource(R.string.battery_label),
        text = stringResource(if (level == 0) R.string.battery_desc_off else R.string.battery_desc_on),
        value = value,
        on = level > 0,
        switchDescription = stringResource(R.string.battery_label),
        onSwitch = { onBatteryGuardChange(!state.batteryGuard) },
        modifier = modifier,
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
            description = stringResource(R.string.battery_label),
            stateText = value,
        )
    }
}

/**
 * A percentage from Off up to [max] on a slider with a stop at each ten. [held] is the level under
 * the finger, or null: the caller's, so its tile can follow it live, and read as a state, since a tap
 * sets and finishes it before anything recomposes. [onPick] gets the final level, 0 for off.
 */
@Composable
private fun LevelSlider(
    level: Int,
    max: Int,
    held: MutableState<Int?>,
    onPick: (Int) -> Unit,
    description: String,
    stateText: String,
    onHeld: (Int?) -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    LiquidSlider(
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
    )
}

/**
 * A square tile that is its own button: the icon, then the name, the state large and a line about it.
 * [texts] are all the lines it can show: it keeps room for the longest, so it stays the same size.
 */
@Composable
private fun ButtonTile(
    icon: Int,
    title: String,
    value: String,
    text: String,
    texts: List<String>,
    lit: Boolean,
    interaction: Modifier,
    touches: MutableInteractionSource,
    modifier: Modifier = Modifier,
    strength: Float = 0.16f,
    turn: () -> Float = { 0f },
) {
    val colors = MaterialTheme.colorScheme
    Tile(
        lit, modifier.squish(touches, to = 0.965f), interaction.indication(touches, LocalIndication.current), strength,
    ) {
        Badge(icon, lit, turn = turn)
        Spacer(Modifier.height(18.dp))
        Text(title, style = BodyText, color = colors.onSurfaceVariant)
        RollingText(value, TileState, colors.onBackground)
        Box(Modifier.padding(top = 4.dp)) {
            texts.forEach { Text(it, style = BodyText, modifier = Modifier.alpha(0f).clearAndSetSemantics {}) }
            AnimatedContent(
                targetState = text,
                transitionSpec = { fadeIn(tween(260, 80)) togetherWith fadeOut(tween(120)) using SizeTransform(clip = false) },
                label = "tileText",
            ) { Text(it, style = BodyText, color = colors.onSurfaceVariant) }
        }
    }
}

/**
 * How the screen is kept on: lit while it is ([active]). There are two ways, so a tap changes to the
 * other one.
 */
@Composable
private fun MethodTile(mode: Mode, active: Boolean, onChange: (Mode) -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val water = LocalWater.current
    val place = remember { Place() }
    val touches = remember { MutableInteractionSource() }
    val other = if (mode == Mode.TIMEOUT) Mode.SERVICE else Mode.TIMEOUT
    val turn = animateFloatAsState(
        if (mode == Mode.TIMEOUT) 0f else 180f, spring(dampingRatio = 0.5f, stiffness = 220f), label = "swap"
    )
    ButtonTile(
        icon = R.drawable.ic_swap,
        title = stringResource(R.string.method_label),
        value = stringResource(if (mode == Mode.TIMEOUT) R.string.mode_timeout else R.string.mode_service),
        text = stringResource(if (mode == Mode.TIMEOUT) R.string.mode_timeout_desc else R.string.mode_service_desc),
        texts = listOf(stringResource(R.string.mode_timeout_desc), stringResource(R.string.mode_service_desc)),
        lit = active,
        strength = 0.28f,
        touches = touches,
        turn = { turn.value },
        interaction = Modifier.clickable(
            interactionSource = touches,
            indication = null,
            role = Role.Button,
            onClickLabel = stringResource(
                R.string.method_switch, stringResource(if (other == Mode.TIMEOUT) R.string.mode_timeout else R.string.mode_service),
            ),
        ) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            place.drop(water, Splash.Control, y = 0.3f)
            onChange(other)
        },
        modifier = modifier.place(place),
    )
}

/** Start at power on: the whole tile is the switch, and is lit while it's on. */
@Composable
private fun BootTile(on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val water = LocalWater.current
    val place = remember { Place() }
    val touches = remember { MutableInteractionSource() }
    ButtonTile(
        icon = R.drawable.ic_power,
        title = stringResource(R.string.boot_label),
        value = stringResource(if (on) R.string.value_on else R.string.value_off),
        text = stringResource(if (on) R.string.boot_desc_on else R.string.boot_desc_off),
        texts = listOf(stringResource(R.string.boot_desc_on), stringResource(R.string.boot_desc_off)),
        lit = on,
        strength = 0.28f,
        touches = touches,
        interaction = Modifier.toggleable(
            value = on, interactionSource = touches, indication = null, role = Role.Switch,
        ) {
            haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            place.drop(water, Splash.Control, y = 0.3f)
            onChange(it)
        },
        modifier = modifier.place(place),
    )
}

/** A one-off shortcut: put the tile in Quick Settings. Goes away once the tile is there. */
@Composable
private fun AddTilePill(modifier: Modifier = Modifier, onAdd: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val glass = glass()
    val touches = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .squish(touches, to = 0.97f)
            .clip(PillShape)
            .background(glass.fill)
            .clickable(touches, LocalIndication.current, role = Role.Button, onClick = onAdd)
            .border(1.dp, glass.edge, PillShape)
            .heightIn(min = 54.dp)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_add), contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.add_tile), style = ActionText, color = colors.primary)
    }
}

/**
 * The theme, as one plain icon in the corner of the page. It shows the current choice (sun, half disc
 * or moon) and each tap moves to the next: light, automatic, dark.
 */
@Composable
private fun ThemeButton(mode: ThemeMode, onChange: (ThemeMode, from: Offset) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val glass = glass()
    val haptics = LocalHapticFeedback.current
    val touches = remember { MutableInteractionSource() }
    val place = remember { Place() }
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
            .place(place)
            .clickable(
                interactionSource = touches,
                indication = null,
                role = Role.Button,
                onClickLabel = stringResource(R.string.theme_switch),
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                val middle = place.at?.takeIf { it.isAttached }
                    ?.let { it.localToRoot(Offset(it.size.width / 2f, it.size.height / 2f)) } ?: Offset.Zero
                onChange(options[(options.indexOf(mode) + 1) % options.size], middle)
            }
            .semantics { contentDescription = current }
            // A round piece of glass a little smaller than the touch area.
            .padding(4.dp)
            .squish(touches, to = 0.86f)
            .clip(CircleShape)
            .background(glass.fill)
            .indication(touches, LocalIndication.current)
            .border(1.dp, glass.edge, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                (fadeIn(tween(220, 60)) + scaleIn(spring(dampingRatio = 0.45f, stiffness = 320f), initialScale = 0.3f)) togetherWith
                    (fadeOut(tween(140)) + scaleOut(tween(160), targetScale = 0.4f))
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
