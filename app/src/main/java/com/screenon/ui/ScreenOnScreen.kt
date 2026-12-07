package com.screenon.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.screenon.KeepAwake
import com.screenon.KeepAwake.Mode
import com.screenon.R
import com.screenon.ui.theme.GlassShade
import com.screenon.ui.theme.GlowAqua
import com.screenon.ui.theme.GlowMint
import com.screenon.ui.theme.GlowSky
import com.screenon.ui.theme.ThemeMode
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

// One small type scale for the whole screen: a page title, the status headline, section
// headings, row titles, supporting text and values. Nothing lighter than regular weight.
private val PageTitle = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp)
private val Headline = TextStyle(
    fontSize = 28.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = (-0.5).sp,
    fontFeatureSettings = "tnum",
)
private val SectionText = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
private val RowTitle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp)
private val BodyText = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp, letterSpacing = 0.1.sp)
private val ValueText = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)
private val ChipText = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp)
private val MetaText = TextStyle(
    fontSize = 13.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.sp,
    fontFeatureSettings = "tnum",
)

private val CardShape = RoundedCornerShape(28.dp)
private val PillShape = RoundedCornerShape(50)

/** A quick start that settles gently: used wherever something grows, slides or spreads. */
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Side padding inside a card, and where a row's text starts (past its icon tile). */
private val CardPad = 16.dp
/** How far a row's touch area sits in from the card's edge, and its shape there. */
private val RowInset = 8.dp
private val RowShape = RoundedCornerShape(20.dp)
private val TouchAlpha = RippleAlpha(draggedAlpha = 0.12f, focusedAlpha = 0.10f, hoveredAlpha = 0.06f, pressedAlpha = 0.10f)
private val TileSize = 40.dp
private val TileGap = 14.dp

/** The setting whose control is open. At most one, so the page stays short and easy to scan. */
private enum class Panel { NONE, DURATION, METHOD, DIM, BATTERY }

/**
 * One scrolling page in three parts: a status card with the power button, the session length,
 * and a list of settings. Each setting is a single row (icon, name, current value) that opens
 * its control underneath when tapped. The theme button sits beside the title.
 *
 * The look is frosted glass: soft colour sits still behind the page, and the cards are
 * translucent sheets with a light edge, so that colour shows through them.
 *
 * Kept smooth by doing the moving parts in the draw phase: animated values are read where they
 * are drawn, so a frame of animation redraws one small layer and recomposes nothing.
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    // Taps answer with a soft wash of the text colour: visible on glass in either theme.
    val touch = RippleConfiguration(color = colors.onBackground, rippleAlpha = TouchAlpha)
    CompositionLocalProvider(LocalRippleConfiguration provides touch) {
        Column(
            Modifier
                .fillMaxSize()
                .pageBackdrop(colors.background)
                // Insets outside the scroll, so rows never slide under the status bar.
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
                Row(
                    Modifier.padding(start = 4.dp, top = 4.dp, bottom = 14.dp),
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

                SectionLabel(stringResource(R.string.duration_label))
                Card(Modifier.padding(CardPad)) {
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
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }

                SectionLabel(stringResource(R.string.options_label))
                Card {
                    MethodRow(state, panel == Panel.METHOD, { flip(Panel.METHOD) }, onModeChange, onGrant)
                    RowDivider()
                    DimRow(state, panel == Panel.DIM, { flip(Panel.DIM) }, onDimChange, onDimLevelChange, onDimPreview, onGrant)
                    RowDivider()
                    BatteryRow(state, panel == Panel.BATTERY, { flip(Panel.BATTERY) }, onBatteryGuardChange, onBatteryLevelChange)
                    RowDivider()
                    BootRow(state.startOnBoot, onStartOnBootChange)
                }

                // A one-off: the whole section goes away once the tile is in Quick Settings.
                AnimatedVisibility(
                    visible = onAddTile != null && !state.tileAdded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column {
                        SectionLabel(stringResource(R.string.shortcut_label))
                        Card { TileRow { onAddTile?.invoke() } }
                    }
                }
            }
        }
    }
}

// ───────────────────────────── glass ─────────────────────────────

/**
 * The page behind everything: the base colour with a few large, soft pools of colour on it.
 * They are gradients built once per size and drawn once; they don't move or scroll, so content
 * passing over them looks like glass sliding over light, at no cost per frame. No blur is
 * involved: the pools are already soft, which is what a blur would have made of them.
 */
private fun Modifier.pageBackdrop(base: Color): Modifier = drawWithCache {
    val light = base.luminance() > 0.5f
    val w = size.width
    val h = size.height
    class Pool(color: Color, alpha: Float, val center: Offset, val radius: Float) {
        val brush = Brush.radialGradient(
            0f to color.copy(alpha = alpha),
            0.55f to color.copy(alpha = alpha * 0.35f),
            1f to color.copy(alpha = 0f),
            center = center,
            radius = radius,
        )
    }
    // Dark soaks colour up, so it gets three hues. On a light page the same would read as a
    // pastel rainbow, so light keeps to the accent's own hue, and only a breath of it.
    val pools = if (light) {
        listOf(
            Pool(GlowAqua, 0.20f, Offset(w * 0.98f, h * 0.06f), w * 1.0f),
            Pool(GlowAqua, 0.10f, Offset(w * 0.05f, h * 0.98f), w * 0.95f),
        )
    } else {
        listOf(
            Pool(GlowAqua, 0.30f, Offset(w * 0.98f, h * 0.08f), w * 1.0f),
            Pool(GlowSky, 0.22f, Offset(w * -0.05f, h * 0.46f), w * 0.9f),
            Pool(GlowMint, 0.16f, Offset(w * 0.9f, h * 0.98f), w * 0.95f),
        )
    }
    onDrawBehind {
        drawRect(base)
        pools.forEach { drawCircle(it.brush, radius = it.radius, center = it.center) }
    }
}

/**
 * The materials the page is made of. [fill] is the sheet of glass a card is cut from and [edge]
 * the light catching its rim, brightest at the top-left corner. [well] is a shallow recess in
 * the glass, for chips and other things that sit in it, and [line] a hairline across it.
 */
private class Glass(val fill: Color, val edge: Brush, val well: Color, val line: Color)

private val LightGlass = Glass(
    fill = Color.White.copy(alpha = 0.74f),
    edge = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.30f))),
    well = GlassShade.copy(alpha = 0.07f),
    line = GlassShade.copy(alpha = 0.10f),
)
private val DarkGlass = Glass(
    fill = Color.White.copy(alpha = 0.07f),
    edge = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.04f))),
    well = Color.Black.copy(alpha = 0.26f),
    line = Color.White.copy(alpha = 0.08f),
)

@Composable
private fun glass(): Glass =
    if (MaterialTheme.colorScheme.background.luminance() > 0.5f) LightGlass else DarkGlass

// ───────────────────────────── building blocks ─────────────────────────────

/** Bold tracked caps above each card, the page's signposts. */
@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = SectionText,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(start = 6.dp, top = 26.dp, bottom = 10.dp)
            .semantics { heading() },
    )
}

/** A generously rounded sheet of glass that groups related controls. */
@Composable
private fun Card(inner: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val glass = glass()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(glass.fill)
            .border(1.dp, glass.edge, CardShape)
            .then(inner),
        content = content,
    )
}

/** Hairline between rows of a card, starting where the row text does. */
@Composable
private fun RowDivider() {
    Box(
        Modifier
            .padding(start = CardPad + TileSize + TileGap)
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

/** The rounded square that carries a row's icon: tinted while its setting is on, plain when off. */
@Composable
private fun IconTile(icon: Int, lit: Boolean) {
    val colors = MaterialTheme.colorScheme
    val fill = stateColor(lit, colors.primaryContainer, glass().well, 260, "tileFill")
    val tint = stateColor(lit, colors.onPrimaryContainer, colors.onSurfaceVariant, 260, "tileTint")
    Box(
        Modifier
            .size(TileSize)
            .clip(RoundedCornerShape(13.dp))
            .background(fill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
    }
}

/** One settings row: icon tile, a name with an optional line under it, and whatever sits at the end. */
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
            .padding(horizontal = RowInset, vertical = 4.dp)
            .clip(RowShape)
            .then(interaction)
            .padding(horizontal = CardPad - RowInset, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, lit)
        Spacer(Modifier.width(TileGap))
        Column(Modifier.weight(1f)) {
            Text(title, style = RowTitle, color = colors.onBackground)
            if (subtitle != null) {
                Text(subtitle, style = BodyText, color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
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
                Text(v, style = ValueText, color = colors.onSurfaceVariant)
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                painterResource(R.drawable.ic_chevron),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = turn },
            )
        }
        notice()
        Reveal(open) {
            Column(
                Modifier.padding(start = CardPad, end = CardPad, bottom = 18.dp),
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
 * Something a setting needs before it can work fully, shown with that setting: a tinted strip with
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
                .background(colors.primaryContainer)
                .clickable(role = Role.Button, onClickLabel = action, onClick = onClick)
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, style = BodyText, color = colors.onPrimaryContainer, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Text(
                action,
                style = ChipText,
                color = colors.onPrimary,
                modifier = Modifier
                    .clip(PillShape)
                    .background(colors.primary)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

// ───────────────────────────── status card ─────────────────────────────

/**
 * Current time, re-read only when something visible changes: the next step of the session track
 * (1/60 of the session) or the next whole minute of the headline, whichever comes first. Nothing
 * ticks without a timer. When time is up, [onExpire] lets the app end the session even if its
 * alarm is running late.
 */
@Composable
private fun rememberCountdownClock(startedAt: Long?, endsAt: Long?, onExpire: () -> Unit): Long {
    val expire by rememberUpdatedState(onExpire)
    val now by produceState(System.currentTimeMillis(), startedAt, endsAt) {
        if (endsAt == null) return@produceState
        val step = ((endsAt - (startedAt ?: endsAt)) / 60).coerceIn(1_000L, 60_000L)
        while (true) {
            value = System.currentTimeMillis()
            val left = endsAt - value
            if (left <= 0L) {
                expire()
                return@produceState
            }
            delay(left % step + 50L)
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

/** Padding inside the status card and the size of its power button; the backdrop is drawn from both. */
private val HeroPad = 22.dp
private val PowerSize = 88.dp

/** How many times the glow breathes before it holds still, and how long half a breath takes. */
private const val BREATHS = 4
private const val HALF_BREATH_MS = 1_900

/**
 * The top card answers "is it on, and for how long?" and holds the one main action. A badge and a
 * headline say the state, a line under them says what happens next, and the power button sits
 * beside them. A timed session adds a track from its start time to its end time.
 *
 * The countdown is read here rather than by the screen, so a tick recomposes this card only.
 */
@Composable
private fun Hero(state: KeepAwake.State, onToggle: () -> Unit, onExpire: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val on = state.active
    val now = rememberCountdownClock(state.startedAt, state.endsAt, onExpire)
    val leftMs = state.endsAt?.let { (it - now).coerceAtLeast(0L) }
    val remaining = if (leftMs != null && state.startedAt != null) {
        (leftMs.toFloat() / (state.endsAt - state.startedAt).coerceAtLeast(1L)).coerceIn(0f, 1f)
    } else 1f
    // Handed on as a State and read only where it's drawn.
    val lit = animateFloatAsState(if (on) 1f else 0f, tween(700, easing = Emphasized), label = "hero")
    val shownLeft = leftMs?.takeIf { on }
    val headline = when {
        !on -> stringResource(R.string.hero_off)
        shownLeft != null -> remainingLabel(shownLeft)
        else -> stringResource(R.string.hero_on)
    }
    val timed = on && state.startedAt != null && state.endsAt != null
    // The last session's times, kept so the track doesn't blank while it folds away.
    val span = remember { LongArray(2) }
    if (timed) {
        span[0] = state.startedAt
        span[1] = state.endsAt
    }
    // Height of the row holding the button, which is where the backdrop's glow is centred.
    var rowHeight by remember { mutableIntStateOf(0) }

    // The glow breathes a few times when a session starts and each time the app is returned to,
    // then holds still, so a session left open on this screen draws nothing further.
    val breath = remember { Animatable(0f) }
    var visits by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { visits++ }
    LaunchedEffect(on, visits) {
        if (on) {
            repeat(BREATHS) {
                breath.animateTo(1f, tween(HALF_BREATH_MS, easing = EaseInOutSine))
                breath.animateTo(0f, tween(HALF_BREATH_MS, easing = EaseInOutSine))
            }
        } else {
            breath.animateTo(0f, tween(300))
        }
    }

    Box(Modifier.fillMaxWidth()) {
        HeroBackdrop(
            lit = lit,
            breath = breath.asState(),
            rowHeight = { rowHeight },
            modifier = Modifier.matchParentSize(),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .padding(HeroPad)
        ) {
            Row(
                Modifier.onSizeChanged { rowHeight = it.height },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    StatusBadge(on)
                    Spacer(Modifier.height(14.dp))
                    // The new headline rises into place as the old one lifts away.
                    AnimatedContent(
                        targetState = headline,
                        transitionSpec = {
                            (fadeIn(tween(260, 60)) + slideInVertically(tween(360, easing = Emphasized)) { it / 3 }) togetherWith
                                (fadeOut(tween(140)) + slideOutVertically(tween(200)) { -it / 3 }) using
                                SizeTransform(clip = false)
                        },
                        label = "headline",
                    ) { text ->
                        BasicText(
                            text,
                            style = Headline.copy(color = colors.onBackground),
                            maxLines = 1,
                            softWrap = false,
                            autoSize = TextAutoSize.StepBased(minFontSize = 19.sp, maxFontSize = Headline.fontSize, stepSize = 1.sp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    StatusLine(state)
                }
                Spacer(Modifier.width(16.dp))
                PowerButton(
                    on = on,
                    onToggle = onToggle,
                    label = stringResource(R.string.tile_label),
                    stateText = headline,
                )
            }
            Reveal(timed) {
                SessionTrack(
                    start = KeepAwake.formatClock(context, span[0]),
                    end = KeepAwake.formatClock(context, span[1]),
                    elapsed = 1f - remaining,
                    modifier = Modifier.padding(top = 20.dp),
                )
            }
        }
    }
}

/**
 * The status card's sheet of glass, and the part of it that moves. Turning on spreads the accent's tint
 * out from the power button until it fills the card, and a soft glow blooms around the button
 * with it; turning off draws both back in. [breath] swells the glow a little and lets it fall.
 *
 * It sits on a layer of its own, under the card's content, and reads its animated values only
 * while drawing, so a frame of animation repaints two circles here and touches nothing else.
 * The glow's gradient is built once per size, not per frame. Once [lit] and [breath] are at
 * rest nothing is redrawn at all.
 */
@Composable
private fun HeroBackdrop(
    lit: State<Float>,
    breath: State<Float>,
    rowHeight: () -> Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val glass = glass()
    // Translucent like the glass it replaces, so the page's colour still shows through it.
    val tint = colors.primaryContainer.copy(alpha = 0.8f)
    val light = colors.background.luminance() > 0.5f
    // A glow has to be brighter than what it falls on. The light theme's accent is a deep teal,
    // which would smudge the card like a shadow, so there the glow is the bright aqua instead.
    val accent = if (light) GlowAqua else colors.primary
    val edgeOn = colors.primary
    val strength = if (light) 0.42f else 0.34f
    val hairline = with(LocalDensity.current) { 1.dp.toPx() }
    val edge = remember(hairline) { Stroke(hairline) }

    Box(
        modifier
            .clip(CardShape)
            .drawWithCache {
                val pad = HeroPad.toPx()
                val button = PowerSize.toPx() / 2
                val c = Offset(
                    if (rtl) pad + button else size.width - pad - button,
                    pad + rowHeight() / 2f,
                )
                // Far enough to cover the corner furthest from the button.
                val reach = hypot(max(c.x, size.width - c.x), max(c.y, size.height - c.y))
                val glowRadius = button * 2.9f
                val glow = Brush.radialGradient(
                    0f to accent.copy(alpha = strength),
                    0.42f to accent.copy(alpha = strength * 0.55f),
                    0.72f to accent.copy(alpha = strength * 0.16f),
                    1f to accent.copy(alpha = 0f),
                    center = c,
                    radius = glowRadius,
                )
                onDrawBehind {
                    val v = lit.value
                    drawRect(glass.fill)
                    if (v > 0f) {
                        drawCircle(tint, radius = reach * v, center = c)
                        val b = breath.value
                        // Blooms from the button as it turns on, then swells with each breath.
                        scale((0.55f + 0.45f * v) * (1f + 0.14f * b), pivot = c) {
                            drawCircle(glow, radius = glowRadius, center = c, alpha = v * (0.72f + 0.28f * b))
                        }
                    }
                    // The glass rim, then the accent colouring it while on.
                    val rimAt = Offset(hairline / 2, hairline / 2)
                    val rimSize = Size(size.width - hairline, size.height - hairline)
                    val rimRadius = CornerRadius(28.dp.toPx() - hairline / 2)
                    drawRoundRect(glass.edge, rimAt, rimSize, rimRadius, style = edge)
                    if (v > 0f) drawRoundRect(edgeOn, rimAt, rimSize, rimRadius, alpha = 0.3f * v, style = edge)
                }
            }
    )
}

/** "ON" or "OFF" in a small pill with a dot, filled with the accent while on. */
@Composable
private fun StatusBadge(on: Boolean) {
    val colors = MaterialTheme.colorScheme
    val fill = stateColor(on, colors.primary, glass().well, 300, "badgeFill")
    val ink = stateColor(on, colors.onPrimary, colors.onSurfaceVariant, 300, "badgeInk")
    Row(
        Modifier
            .clip(PillShape)
            .background(fill)
            .padding(start = 10.dp, end = 12.dp, top = 5.dp, bottom = 5.dp)
            .clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(ink)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            stringResource(if (on) R.string.dial_on else R.string.dial_off).uppercase(),
            style = SectionText.copy(fontSize = 11.sp),
            color = ink,
        )
    }
}

/**
 * The line under the headline, with what the headline can't say: when it ends and what the
 * timeout goes back to.
 */
@Composable
private fun StatusLine(state: KeepAwake.State) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    AnimatedContent(
        targetState = Triple(state.active, state.restoreTimeout, state.endsAt),
        transitionSpec = { fadeIn(tween(300, 120)) togetherWith fadeOut(tween(150)) },
        label = "status",
    ) { (on, restore, endsAt) ->
        val until = endsAt?.let { KeepAwake.formatClock(context, it) }
        Text(
            when {
                !on -> stringResource(R.string.hint_off)
                until != null && restore != null -> stringResource(
                    R.string.hint_on_timeout_timed, until, KeepAwake.formatTimeout(context, restore)
                )
                until != null -> stringResource(R.string.hint_on_service_timed, until)
                restore != null -> stringResource(
                    R.string.hint_on_timeout, KeepAwake.formatTimeout(context, restore)
                )
                else -> stringResource(R.string.hint_on_service)
            },
            style = BodyText,
            color = if (on) colors.onBackground.copy(alpha = 0.78f) else colors.onSurfaceVariant,
        )
    }
}

/**
 * The main action: a round power button, tinted while off and solid accent with a soft halo while
 * on. It gives a little under the finger.
 */
@Composable
private fun PowerButton(on: Boolean, onToggle: () -> Unit, label: String, stateText: String) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val t = animateFloatAsState(if (on) 1f else 0f, tween(500, easing = Emphasized), label = "power")
    val scale = animateFloatAsState(
        if (pressed) 0.94f else 1f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "press"
    )
    val accent = colors.primary
    val rest = colors.primaryContainer
    val onAccent = colors.onPrimary

    Box(
        Modifier
            .size(PowerSize)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(CircleShape)
            .toggleable(
                value = on,
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
            ) {
                haptics.performHapticFeedback(
                    if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                )
                onToggle()
            }
            .semantics {
                contentDescription = label
                stateDescription = stateText
            }
            .drawBehind {
                val v = t.value
                val c = center
                val outer = size.minDimension / 2
                if (v > 0f) drawCircle(accent.copy(alpha = 0.18f * v), radius = outer)
                drawCircle(lerp(rest, accent, v), radius = outer - 8.dp.toPx())
                // The power glyph: a broken ring with a stem through the gap.
                val ink = lerp(accent, onAccent, v)
                val g = 12.dp.toPx()
                val stroke = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    ink, startAngle = -52f, sweepAngle = 284f, useCenter = false,
                    topLeft = Offset(c.x - g, c.y - g + 1.dp.toPx()), size = Size(2 * g, 2 * g),
                    style = stroke,
                )
                drawLine(
                    ink,
                    Offset(c.x, c.y - g - 2.dp.toPx()),
                    Offset(c.x, c.y - 1.dp.toPx()),
                    stroke.width,
                    StrokeCap.Round,
                )
            }
    )
}

/**
 * A timed session from its start time to its end time, with a marker for now. Only described
 * visually: the power button already tells screen readers how long is left.
 */
@Composable
private fun SessionTrack(start: String, end: String, elapsed: Float, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val at by animateFloatAsState(elapsed.coerceIn(0f, 1f), tween(700, easing = FastOutSlowInEasing), label = "track")
    val accent = colors.primary
    val rail = colors.onBackground.copy(alpha = 0.12f)
    val core = colors.onPrimary
    Row(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(start, style = MetaText, color = colors.onBackground.copy(alpha = 0.7f))
        Canvas(
            Modifier
                .weight(1f)
                .padding(horizontal = 14.dp)
                .height(24.dp)
        ) {
            val y = size.height / 2
            val knob = 7.dp.toPx()
            val from = if (rtl) size.width - knob else knob
            val to = if (rtl) knob else size.width - knob
            val x = from + (to - from) * at
            drawLine(rail, Offset(from, y), Offset(to, y), 4.dp.toPx(), StrokeCap.Round)
            drawLine(accent, Offset(from, y), Offset(x, y), 4.dp.toPx(), StrokeCap.Round)
            drawCircle(accent.copy(alpha = 0.2f), radius = knob * 1.7f, center = Offset(x, y))
            drawCircle(accent, radius = knob, center = Offset(x, y))
            drawCircle(core, radius = knob * 0.4f, center = Offset(x, y))
        }
        Text(end, style = MetaText.copy(fontWeight = FontWeight.SemiBold), color = colors.onBackground)
    }
}

// ───────────────────────────── session length ─────────────────────────────

/** Slot key for the user's own length at the end of the choices. */
private const val CUSTOM = -1

/** Where the custom slider starts before the user has set a length of their own. */
private const val DEFAULT_CUSTOM = 45

/**
 * Session length as a grid of pills; ∞ is shown as the app's glyph. The last one is the user's
 * own length: "Custom" until one is set, then that length. Tapping it opens a slider underneath
 * (tap again, or pick a preset, to close it).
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
    // Step index under the finger while the slider is held; the pill follows it live.
    var dragStep by remember { mutableStateOf<Int?>(null) }
    val steps = KeepAwake.CUSTOM_STEPS
    val shown = dragStep?.let { steps[it] } ?: custom
    val key = if (selected in KeepAwake.DURATIONS) selected else CUSTOM

    Column(Modifier.fillMaxWidth()) {
        ChipGrid(
            options = KeepAwake.DURATIONS + CUSTOM,
            selected = if (open) CUSTOM else key,
            onSelect = { option ->
                if (option == CUSTOM) {
                    onOpen(true)
                    // A length already set is picked straight away; a first one waits for the slider.
                    if (custom != null) onSelect(custom)
                } else {
                    if (open) onOpen(false)
                    onSelect(option)
                }
            },
            onReselect = { option -> if (option == CUSTOM) onOpen(!open) },
            describe = { option ->
                when (option) {
                    CUSTOM -> custom?.let { stringResource(R.string.duration_custom_set, lengthLong(it)) }
                        ?: stringResource(R.string.duration_custom)
                    0 -> stringResource(R.string.duration_forever)
                    else -> lengthLong(option)
                }
            },
        ) { option, tint, style ->
            when {
                option == 0 -> Icon(
                    painterResource(R.drawable.ic_screen_on),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp),
                )
                // The user's own length carries a small pencil: it's the one that can be changed.
                option == CUSTOM -> Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        shown?.let { lengthShort(it) } ?: stringResource(R.string.duration_custom_short),
                        style = style.copy(color = tint),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        painterResource(R.drawable.ic_edit),
                        contentDescription = null,
                        tint = tint.copy(alpha = 0.8f),
                        modifier = Modifier.size(13.dp),
                    )
                }
                else -> Text(lengthShort(option), style = style, color = tint, maxLines = 1)
            }
        }

        Reveal(open) {
            val start = (custom ?: DEFAULT_CUSTOM).let { c -> steps.indexOfFirst { it >= c }.coerceAtLeast(0) }
            val index = dragStep ?: start
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 4.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(lengthShort(steps.first()), style = MetaText, color = colors.onSurfaceVariant)
                TrackSlider(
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

/** "15 min", "3 hr", "1h 45m": short enough for a pill. */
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

/**
 * Options as pills, three to a row with room to breathe: the chosen one filled with the accent
 * and its text reversed out, the rest in the page colour. Used for the session length and the
 * battery guard.
 */
@Composable
private fun ChipGrid(
    options: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    describe: @Composable (Int) -> String,
    modifier: Modifier = Modifier,
    onReselect: ((Int) -> Unit)? = null,
    content: @Composable (option: Int, tint: Color, style: TextStyle) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val perRow = 3
    val well = glass().well
    Column(
        modifier
            .fillMaxWidth()
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { option ->
                    val isSelected = option == selected
                    val fill = stateColor(isSelected, colors.primary, well, 200, "chipFill")
                    val tint = stateColor(isSelected, colors.onPrimary, colors.onBackground, 200, "chipFg")
                    val description = describe(option)
                    Box(
                        Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(PillShape)
                            .background(fill)
                            .selectable(selected = isSelected, role = Role.RadioButton) {
                                val action = if (!isSelected) onSelect else onReselect
                                if (action != null) {
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                    action(option)
                                }
                            }
                            .clearAndSetSemantics {
                                contentDescription = description
                                this.selected = isSelected
                            }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        content(option, tint, ChipText)
                    }
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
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
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
        ) { i, tint ->
            Text(
                stringResource(if (Mode.entries[i] == Mode.TIMEOUT) R.string.mode_timeout else R.string.mode_service),
                style = ChipText,
                color = tint,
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
                modifier = Modifier.padding(start = 4.dp, top = 12.dp),
            )
        }
    }
}

/**
 * Dimming as a level bar: Off at the left, then each level, filled up to the chosen one. While
 * the bar is held this screen shows the level under the finger, so it can be judged before
 * it's kept.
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
    val haptics = LocalHapticFeedback.current
    val levels = KeepAwake.DIM_LEVELS
    // Step 0 is Off; a level saved between steps (from an older version) shows as the nearest one.
    val saved = if (!state.dim) 0 else levels.indexOf(levels.minBy { abs(it - state.dimLevel) }) + 1
    var drag by remember { mutableStateOf<Int?>(null) }
    val index = drag ?: saved
    val value = if (index == 0) stringResource(R.string.value_off) else stringResource(R.string.dim_value, levels[index - 1])

    ExpandableRow(
        icon = R.drawable.ic_dim,
        title = stringResource(R.string.dim_label),
        value = value,
        lit = index > 0,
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
        LevelBar(
            labels = listOf(stringResource(R.string.value_off)) + levels.map { "$it" },
            index = index,
            onIndex = { i ->
                if (i != drag) {
                    if (drag != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                    drag = i
                    onDimPreview(if (i == 0) null else levels[i - 1])
                }
            },
            onFinish = {
                val i = drag
                drag = null
                onDimPreview(null)
                if (i != null && i != saved) {
                    if (i == 0) {
                        onDimChange(false)
                    } else {
                        onDimLevelChange(levels[i - 1])
                        if (!state.dim) onDimChange(true)
                    }
                }
            },
            description = stringResource(R.string.dim_label),
            stateText = value,
        )
        Text(
            stringResource(R.string.dim_hint),
            style = BodyText,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 12.dp),
        )
    }
}

/** The "Off" slot among the battery guard's levels. */
private const val OFF_LEVEL = 0

/**
 * Battery guard: what it does at the chosen level (or that it's off), with the levels laid out to
 * pick directly: Off, then each percentage.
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
    val levels = KeepAwake.BATTERY_LEVELS
    val on = state.batteryGuard
    // A level saved between the offered ones shows as the nearest.
    val level = levels.minBy { abs(it - state.batteryLevel) }
    val off = stringResource(R.string.value_off)
    val description = if (on) stringResource(R.string.battery_desc_on, level) else stringResource(R.string.battery_desc_off)

    ExpandableRow(
        icon = R.drawable.ic_battery,
        title = stringResource(R.string.battery_label),
        value = if (on) stringResource(R.string.dim_value, level) else off,
        lit = on,
        open = open,
        onToggle = onToggle,
    ) {
        AnimatedContent(
            targetState = description,
            transitionSpec = { fadeIn(tween(200, 60)) togetherWith fadeOut(tween(120)) },
            label = "batteryDesc",
        ) { d ->
            Text(
                d,
                style = BodyText,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 12.dp),
            )
        }
        ChipGrid(
            options = listOf(OFF_LEVEL) + levels,
            selected = if (on) level else OFF_LEVEL,
            onSelect = { l ->
                if (l == OFF_LEVEL) {
                    onBatteryGuardChange(false)
                } else {
                    onBatteryLevelChange(l)
                    if (!on) onBatteryGuardChange(true)
                }
            },
            describe = { if (it == OFF_LEVEL) off else stringResource(R.string.battery_value, it) },
        ) { option, tint, style ->
            Text(
                if (option == OFF_LEVEL) off else stringResource(R.string.dim_value, option),
                style = style,
                color = tint,
                maxLines = 1,
            )
        }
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
            style = ChipText,
            color = colors.onPrimary,
            modifier = Modifier
                .clip(PillShape)
                .background(colors.primary)
                .padding(horizontal = 18.dp, vertical = 9.dp)
                .clearAndSetSemantics {},
        )
    }
}

/**
 * The theme, as one round button beside the title. It shows the current choice (sun, half disc
 * or moon) and each tap moves to the next: light, automatic, dark.
 */
@Composable
private fun ThemeButton(mode: ThemeMode, onChange: (ThemeMode) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val glass = glass()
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
            .size(44.dp)
            .clip(CircleShape)
            .background(glass.fill)
            .border(1.dp, glass.edge, CircleShape)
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
                tint = colors.onBackground,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

// ───────────────────────────── controls ─────────────────────────────

/**
 * A segmented control: a pill in the page colour with an accent thumb that glides to the chosen
 * segment, whose content is reversed out of it.
 */
@Composable
private fun Segmented(
    count: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (index: Int, tint: Color) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val pos by animateFloatAsState(
        selected.toFloat(), spring(dampingRatio = 0.8f, stiffness = 500f), label = "segment"
    )
    val thumb = colors.primary
    val trough = glass().well
    Row(
        modifier
            .selectableGroup()
            .drawBehind {
                drawRoundRect(trough, cornerRadius = CornerRadius(size.height / 2))
                val inset = 4.dp.toPx()
                val segment = size.width / count
                val at = if (rtl) count - 1 - pos else pos
                val thumbSize = Size(segment - 2 * inset, size.height - 2 * inset)
                drawRoundRect(
                    thumb,
                    topLeft = Offset(segment * at + inset, inset),
                    size = thumbSize,
                    cornerRadius = CornerRadius(thumbSize.height / 2),
                )
            },
    ) {
        repeat(count) { i ->
            val isSelected = i == selected
            val tint = stateColor(isSelected, colors.onPrimary, colors.onSurfaceVariant, 220, "segmentFg")
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(PillShape)
                    .selectable(selected = isSelected, role = Role.RadioButton) {
                        if (!isSelected) {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(i)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                content(i, tint)
            }
        }
    }
}

/**
 * A level as a tall pill that fills with the accent from the start up to the chosen stop, with
 * every stop's name written inside it: the same bar the notification shows. Follows the finger
 * once it moves sideways (so vertical swipes still scroll the page), jumps on a tap, and calls
 * [onFinish] on release. The fill is drawn from an animated value read only while drawing.
 */
@Composable
private fun LevelBar(
    labels: List<String>,
    index: Int,
    onIndex: (Int) -> Unit,
    onFinish: () -> Unit,
    description: String,
    stateText: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val count = labels.size
    val pos = animateFloatAsState(index.toFloat(), spring(dampingRatio = 0.85f, stiffness = 600f), label = "level")
    val pick by rememberUpdatedState(onIndex)
    val finish by rememberUpdatedState(onFinish)
    val fill = colors.primary
    val well = glass().well

    Row(
        modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(PillShape)
            .pointerInput(rtl, count) {
                fun at(x: Float): Int {
                    val i = (x / (size.width / count.toFloat())).toInt().coerceIn(0, count - 1)
                    return if (rtl) count - 1 - i else i
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> c.consume() }
                    if (slop != null) {
                        pick(at(slop.position.x))
                        horizontalDrag(slop.id) {
                            pick(at(it.position.x))
                            it.consume()
                        }
                        finish()
                    } else {
                        val up = currentEvent.changes.firstOrNull { it.id == down.id }
                        if (up != null && !up.pressed &&
                            (up.position - down.position).getDistance() < viewConfiguration.touchSlop
                        ) {
                            pick(at(up.position.x))
                            finish()
                        }
                    }
                }
            }
            .semantics(mergeDescendants = true) {
                contentDescription = description
                stateDescription = stateText
                progressBarRangeInfo = ProgressBarRangeInfo(index.toFloat(), 0f..(count - 1).toFloat(), count - 2)
                setProgress { v ->
                    pick(v.roundToInt().coerceIn(0, count - 1))
                    finish()
                    true
                }
            }
            .drawBehind {
                drawRect(well)
                val cell = size.width / count
                val w = (cell * (pos.value + 1f)).coerceIn(size.height, size.width)
                drawRoundRect(
                    fill,
                    topLeft = Offset(if (rtl) size.width - w else 0f, 0f),
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(size.height / 2),
                )
            },
    ) {
        labels.forEachIndexed { i, text ->
            val tint = stateColor(i <= index, colors.onPrimary, colors.onSurfaceVariant, 160, "levelFg")
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text,
                    style = MetaText.copy(fontWeight = if (i == index) FontWeight.Bold else FontWeight.Medium),
                    color = tint,
                    maxLines = 1,
                )
            }
        }
    }
}

/** A switch: a pill that fills with the accent, with a round knob gliding across. */
@Composable
private fun Switch(on: Boolean) {
    val colors = MaterialTheme.colorScheme
    val t by animateFloatAsState(
        if (on) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 500f), label = "switch"
    )
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val accent = colors.primary
    val trough = colors.outline
    // A white knob disappears on a dark trough, so the dark theme uses the muted ink instead.
    val knobOff = if (colors.background.luminance() > 0.5f) colors.surfaceContainer else colors.onSurfaceVariant
    val knobOn = colors.onPrimary
    Box(
        Modifier
            .size(width = 50.dp, height = 30.dp)
            .drawBehind {
                val v = t.coerceIn(0f, 1f)
                val h = size.height
                drawRoundRect(lerp(trough, accent, v), cornerRadius = CornerRadius(h / 2))
                val travel = (size.width - h) * (if (rtl) 1f - t else t)
                drawCircle(lerp(knobOff, knobOn, v), radius = h / 2 - 4.dp.toPx(), center = Offset(h / 2 + travel, h / 2))
            }
    )
}

/**
 * A slim track with an accent knob. Follows the finger once it moves sideways (so vertical swipes
 * still scroll the page), jumps on a tap, and calls [onFinish] on release. With [steps], a dot
 * marks each stop; the dots up to the knob light up, and the knob springs from stop to stop. The
 * stops then sit at the centres of equal cells, so a row of labels laid out in equal weights
 * lines up under them.
 */
@Composable
private fun TrackSlider(
    value: Float,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit,
    description: String,
    stateText: String,
    modifier: Modifier = Modifier,
    steps: Int = 0,
) {
    val colors = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val knobAt by animateFloatAsState(value, spring(dampingRatio = 0.72f, stiffness = 700f), label = "knob")
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onFinish)
    var held by remember { mutableStateOf(false) }
    val halo by animateFloatAsState(if (held) 1f else 0f, tween(180), label = "halo")
    val accent = colors.primary
    val rail = colors.outline
    val stop = colors.onSurfaceVariant.copy(alpha = 0.45f)
    val core = colors.surfaceContainer
    val knob = 10.dp
    // Where the track starts and ends: a knob's width in, or half a cell when there are stops.
    fun inset(width: Float, knobPx: Float) = if (steps > 0) width / (2 * (steps + 1)) else knobPx

    Box(
        modifier
            .height(44.dp)
            .pointerInput(rtl, steps) {
                val pad = inset(size.width.toFloat(), knob.toPx())
                fun at(x: Float): Float {
                    val f = ((x - pad) / (size.width - 2 * pad)).coerceIn(0f, 1f)
                    return if (rtl) 1f - f else f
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
            .drawBehind {
                val k = knob.toPx()
                val pad = inset(size.width, k)
                val y = size.height / 2
                val from = if (rtl) size.width - pad else pad
                val dir = if (rtl) -1 else 1
                val span = size.width - 2 * pad
                val x = from + dir * span * knobAt
                drawLine(rail, Offset(pad, y), Offset(size.width - pad, y), 4.dp.toPx(), StrokeCap.Round)
                drawLine(accent, Offset(from, y), Offset(x, y), 4.dp.toPx(), StrokeCap.Round)
                if (steps > 0) {
                    for (s in 0..steps) {
                        val f = s / steps.toFloat()
                        drawCircle(
                            if (f <= knobAt + 0.001f) accent else stop,
                            radius = 3.dp.toPx(),
                            center = Offset(from + dir * span * f, y),
                        )
                    }
                }
                drawCircle(accent.copy(alpha = 0.12f + 0.14f * halo), radius = k * 1.9f, center = Offset(x, y))
                drawCircle(accent, radius = k, center = Offset(x, y))
                drawCircle(core, radius = k * 0.4f, center = Offset(x, y))
            }
    )
}
