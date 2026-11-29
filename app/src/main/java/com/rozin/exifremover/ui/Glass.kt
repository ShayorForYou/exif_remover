package com.rozin.exifremover.ui

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// The liquid glass toolkit: an aurora backdrop that every screen floats over, translucent surfaces with a bright
// specular rim, real backdrop blur for bars that sit on top of scrolling content, and springy press feedback.

/** Shared blur state: the aurora and each screen's scrolling content draw into it; floating bars blur it. */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

@Composable
fun isGlassDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * Paints the aurora behind [content] and provides the blur state. [animated] lets the colour fields drift slowly;
 * screens with a lot of blur over them pass false, so the backdrop isn't re-blurred every frame.
 */
@Composable
fun GlassBackdrop(animated: Boolean, content: @Composable () -> Unit) {
    val haze = rememberHazeState()
    Box(Modifier.fillMaxSize()) {
        Aurora(animated, Modifier.fillMaxSize().hazeSource(haze, zIndex = 0f))
        CompositionLocalProvider(LocalHazeState provides haze, content = content)
    }
}

/** Marks scrolling content as something the floating glass bars blur. Bars must be siblings, not children. */
fun Modifier.glassSource(): Modifier = composed {
    val haze = LocalHazeState.current
    if (haze == null) this else hazeSource(haze, zIndex = 1f)
}

private class Blob(val x: Float, val y: Float, val radius: Float, val color: Color, val drift: Float, val phase: Float)

// Kept faint: just enough colour for the glass to have something to sit on, never a feature in itself.
private val LightBlobs = listOf(
    Blob(0.08f, 0.04f, 0.70f, Color(0xFFB9CCF5).copy(alpha = 0.45f), 0.03f, 0.0f),
    Blob(1.00f, 0.30f, 0.55f, Color(0xFFE9D6E4).copy(alpha = 0.40f), 0.03f, 1.7f),
    Blob(0.85f, 1.00f, 0.60f, Color(0xFFD3E6E1).copy(alpha = 0.40f), 0.03f, 4.6f),
)

private val DarkBlobs = listOf(
    Blob(0.08f, 0.02f, 0.70f, Color(0xFF2A3F78).copy(alpha = 0.30f), 0.03f, 0.0f),
    Blob(1.00f, 0.35f, 0.55f, Color(0xFF3B2F5C).copy(alpha = 0.22f), 0.03f, 1.7f),
    Blob(0.85f, 1.00f, 0.60f, Color(0xFF1D4049).copy(alpha = 0.22f), 0.03f, 4.6f),
)

@Composable
private fun Aurora(animated: Boolean, modifier: Modifier) {
    val base = MaterialTheme.colorScheme.background
    val blobs = if (isGlassDark()) DarkBlobs else LightBlobs
    val phase = remember { Animatable(0f) }
    LaunchedEffect(animated) {
        // Holds still where it is when paused, and entirely when animations are off in system settings.
        if (!animated || !ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        while (true) phase.animateTo(phase.value + 1f, tween(AURORA_CYCLE_MS, easing = LinearEasing))
    }
    // Read only while drawing, so the drift redraws without recomposing anything.
    Spacer(
        modifier.drawBehind {
            drawRect(base)
            val t = phase.value * 2f * PI.toFloat()
            blobs.forEach { b ->
                val center = Offset(
                    size.width * (b.x + b.drift * sin(t + b.phase)),
                    size.height * (b.y + b.drift * cos(t * 0.8f + b.phase)),
                )
                val radius = size.maxDimension * b.radius
                drawCircle(
                    Brush.radialGradient(listOf(b.color, b.color.copy(alpha = 0f)), center = center, radius = radius),
                    radius = radius,
                    center = center,
                )
            }
        },
    )
}

private const val AURORA_CYCLE_MS = 45_000

/** Bright top-left and bottom-right edges, faint between: how light catches the rim of a glass pane. */
@Composable
private fun rimBrush(): Brush {
    val dark = isGlassDark()
    return Brush.linearGradient(
        0f to Color.White.copy(alpha = if (dark) 0.14f else 0.75f),
        0.5f to Color.White.copy(alpha = if (dark) 0.04f else 0.35f),
        1f to Color.White.copy(alpha = if (dark) 0.07f else 0.55f),
        start = Offset.Zero,
        end = Offset.Infinite,
    )
}

/** A soft highlight across the top half, like a reflection on curved glass. */
@Composable
private fun sheenBrush(): Brush {
    val dark = isGlassDark()
    return Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (dark) 0.03f else 0.15f),
        0.5f to Color.Transparent,
    )
}

/**
 * Translucent glass for surfaces inside the content: the aurora behind is smooth, so a tinted pane reads the same as
 * a blurred one without the cost. [tint] replaces the neutral frosting, e.g. for warnings.
 */
fun Modifier.glass(shape: Shape, tint: Color = Color.Unspecified): Modifier = composed {
    val dark = isGlassDark()
    val fill = if (tint.isSpecified) tint else if (dark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.66f)
    clip(shape).background(fill).background(sheenBrush()).border(1.dp, rimBrush(), shape)
}

/** Glass that really blurs what scrolls under it; for bars and buttons floating over content. */
fun Modifier.glassBar(shape: Shape): Modifier = composed {
    val haze = LocalHazeState.current
    val dark = isGlassDark()
    val base = MaterialTheme.colorScheme.background
    val frost = if (dark) Color(0xFF10131B).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.55f)
    clip(shape)
        .then(
            if (haze == null) {
                Modifier.background(frost.copy(alpha = 0.92f))
            } else {
                Modifier.hazeEffect(haze) {
                    blurRadius = 28.dp
                    backgroundColor = base
                    tints = listOf(HazeTint(frost))
                    fallbackTint = HazeTint(frost.copy(alpha = 0.92f))
                    noiseFactor = 0f
                }
            },
        )
        .background(sheenBrush())
        .border(1.dp, rimBrush(), shape)
}

/** Sinks a little under the finger and springs back with a slight overshoot. */
fun Modifier.pressScale(interaction: InteractionSource, pressed: Float = 0.95f): Modifier = composed {
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (isPressed) 1f - (1f - pressed) / 2f else 1f,
        spring(dampingRatio = 0.8f, stiffness = 700f),
        label = "pressScale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Rises into place a beat after the one before it; [order] staggers a screen's sections. */
fun Modifier.entrance(order: Int): Modifier = composed {
    val progress = remember { Animatable(if (ValueAnimator.areAnimatorsEnabled()) 0f else 1f) }
    LaunchedEffect(Unit) {
        delay(order * ENTRANCE_STAGGER_MS)
        progress.animateTo(1f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow))
    }
    graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * 10.dp.toPx()
    }
}

private const val ENTRANCE_STAGGER_MS = 35L

/**
 * Capsule button. [prominent] is the filled blue call to action with a soft coloured glow; otherwise it's clear
 * glass. [floating] uses real blur, for buttons that sit over scrolling content.
 */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    prominent: Boolean = true,
    floating: Boolean = false,
    height: Dp = 52.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val contentColor = if (prominent) colors.onPrimary else colors.onSurface
    val surface = when {
        // A solid fill with only a whisper of top light: confident, no glow.
        prominent -> Modifier
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(lerp(colors.primary, Color.White, 0.06f), colors.primary)))
        floating -> Modifier.glassBar(CircleShape)
        else -> Modifier.glass(CircleShape)
    }
    Row(
        modifier
            .pressScale(interaction)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .height(height)
            .then(surface)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = contentColor),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(color = contentColor)) { content() }
        }
    }
}

/** Round glass icon button; [floating] blurs what's behind it. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    floating: Boolean = false,
    size: Dp = 44.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .pressScale(interaction, pressed = 0.88f)
            .size(size)
            .then(if (floating) Modifier.glassBar(CircleShape) else Modifier.glass(CircleShape))
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
    }
}

/** A glass panel for grouping rows. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    tint: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.glass(shape, tint), content = content)
}

/** Small uppercase heading above a group, with an optional quieter hint. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, hint: String? = null) {
    val colors = MaterialTheme.colorScheme
    Row(modifier.padding(start = 6.dp, top = 30.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        if (hint != null) Text("  ·  $hint", style = MaterialTheme.typography.labelSmall, color = colors.outline)
    }
}

/** Icon on a quietly tinted glass disc. */
@Composable
fun GlowOrb(icon: ImageVector, tint: Color, modifier: Modifier = Modifier, size: Dp = 52.dp) {
    Box(
        modifier.size(size).glass(CircleShape, tint.copy(alpha = if (isGlassDark()) 0.12f else 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.44f))
    }
}

/** One choice in a [LiquidSegmented] control. Icon-only segments need a [description] for screen readers. */
class Segment<T>(val value: T, val label: String? = null, val icon: ImageVector? = null, val description: String? = label)

/**
 * Segmented control with a glass pill that slides to the selection. Its leading edge moves first and the trailing
 * edge catches up, so the pill stretches like a drop of liquid on the way.
 */
@Composable
fun <T> LiquidSegmented(
    segments: List<Segment<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    inset: Dp = 4.dp,
) {
    val colors = MaterialTheme.colorScheme
    val dark = isGlassDark()
    val index = segments.indexOfFirst { it.value == selected }.coerceAtLeast(0)
    val previous = remember { mutableIntStateOf(index) }
    val movingRight = index >= previous.intValue
    SideEffect { previous.intValue = index }

    BoxWithConstraints(modifier.height(height).glass(CircleShape).padding(inset)) {
        val segment = maxWidth / segments.size
        val fast = spring<Dp>(dampingRatio = 0.9f, stiffness = 650f)
        val slow = spring<Dp>(dampingRatio = 0.9f, stiffness = 450f)
        val left by animateDpAsState(segment * index, if (movingRight) slow else fast, label = "pillLeft")
        val right by animateDpAsState(segment * (index + 1), if (movingRight) fast else slow, label = "pillRight")
        Box(
            Modifier
                .offset { IntOffset(left.roundToPx(), 0) }
                .width(right - left)
                .fillMaxHeight()
                .shadow(if (dark) 0.dp else 2.dp, CircleShape, ambientColor = PillShadow, spotColor = PillShadow)
                .clip(CircleShape)
                .background(if (dark) Color.White.copy(alpha = 0.12f) else Color.White)
                .border(1.dp, rimBrush(), CircleShape),
        )
        Row(Modifier.fillMaxSize()) {
            segments.forEachIndexed { i, item ->
                val active = i == index
                val tint by animateColorAsState(if (active) colors.onSurface else colors.onSurfaceVariant, label = "segTint")
                val describe = item.label == null && item.description != null
                Row(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(selected = active, role = Role.RadioButton) { onSelect(item.value) }
                        .then(if (describe) Modifier.semantics { contentDescription = item.description.orEmpty() } else Modifier),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.icon != null) {
                        Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(if (item.label == null) 16.dp else 18.dp))
                    }
                    if (item.icon != null && item.label != null) Spacer(Modifier.width(8.dp))
                    if (item.label != null) Text(item.label, style = MaterialTheme.typography.labelLarge, color = tint, maxLines = 1)
                }
            }
        }
    }
}

private val PillShadow = Color(0x331B2A4A)

/** iOS-style switch drawn as a status: the row around it owns the tap and the semantics. */
@Composable
fun LiquidSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val track by animateColorAsState(if (checked) colors.primary else colors.onSurface.copy(alpha = 0.12f), label = "switchTrack")
    val travel by animateDpAsState(
        if (checked) 20.dp else 0.dp,
        spring(dampingRatio = 0.85f, stiffness = 600f),
        label = "switchThumb",
    )
    Box(
        modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .background(track)
            .padding(2.dp),
    ) {
        Box(
            Modifier
                .offset { IntOffset(travel.roundToPx(), 0) }
                .size(27.dp)
                .shadow(3.dp, CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

enum class Tone { NEUTRAL, ERROR, LOCATION }

/** Inline message in a tinted glass panel, with an optional action under the text. */
@Composable
fun GlassNotice(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.NEUTRAL,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val accent = when (tone) {
        Tone.NEUTRAL -> colors.onSurfaceVariant
        Tone.ERROR -> colors.error
        Tone.LOCATION -> colors.tertiary
    }
    val tint = if (tone == Tone.NEUTRAL) Color.Unspecified else accent.copy(alpha = if (isGlassDark()) 0.14f else 0.10f)
    GlassCard(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small, tint = tint) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
        }
        if (action != null) Box(Modifier.align(Alignment.End).padding(end = 6.dp, bottom = 4.dp)) { action() }
    }
}

/**
 * Thin progress ring in the accent colour. [progress] is eased, so jumps in a batch still glide; a single photo
 * (no measurable steps) gets a short arc turning slowly instead.
 */
@Composable
fun LiquidRing(progress: Float, modifier: Modifier = Modifier, stroke: Dp = 4.dp, indeterminate: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val eased by animateFloatAsState(progress, spring(dampingRatio = 1f, stiffness = 120f), label = "ring")
    val spin by rememberInfiniteTransition(label = "ringSpin").animateFloat(
        0f, 360f, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "ringAngle",
    )
    val track = colors.onSurface.copy(alpha = 0.08f)
    Canvas(modifier) {
        val px = stroke.toPx()
        val arcSize = Size(size.width - px, size.height - px)
        val topLeft = Offset(px / 2, px / 2)
        drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(px))
        if (indeterminate) {
            rotate(spin) { drawArc(colors.primary, -90f, 70f, false, topLeft, arcSize, style = Stroke(px, cap = StrokeCap.Round)) }
        } else {
            drawArc(colors.primary, -90f, 360f * eased.coerceIn(0f, 1f), false, topLeft, arcSize, style = Stroke(px, cap = StrokeCap.Round))
        }
    }
}

/** Space under the last item of a scrolling screen, so its floating bar never covers it. */
val FloatingBarClearance = 120.dp

/** Frosted strip behind the status bar, so content scrolling up under the clock stays legible. */
@Composable
fun StatusBarGlass() {
    val haze = LocalHazeState.current
    val dark = isGlassDark()
    val base = MaterialTheme.colorScheme.background
    val frost = if (dark) Color(0xFF10131B).copy(alpha = 0.6f) else Color.White.copy(alpha = 0.6f)
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .then(
                if (haze == null) {
                    Modifier.background(frost)
                } else {
                    Modifier.hazeEffect(haze) {
                        blurRadius = 24.dp
                        backgroundColor = base
                        tints = listOf(HazeTint(frost))
                        noiseFactor = 0f
                    }
                },
            ),
    )
}
