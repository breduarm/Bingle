package com.beam.bingle.ui.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/** How a read-only Card shows the Cells of a won shape. */
internal enum class WinStyle {
    /** A thick outline in the theme color: the finished-game view (spec 013 Non-goals). */
    Outline,

    /** A gold neon glow with a gentle sparkle while playing (spec 013 AC-17); still with reduced motion (AC-20). */
    Glow,
}

/**
 * The gold of a win (spec 013 UX notes). A won Cell's dauber is [dauber] with its number in [onDauber] (over 10:1),
 * so the number stays readable (AC-21). [border] keeps at least 3:1 against the Card's surface in light and dark
 * mode; [glow] is the neon light around it.
 */
internal class WinGold(val border: Color, val glow: Color, val dauber: Color, val onDauber: Color)

@Composable
internal fun winGold(): WinGold =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
        WinGold(border = Color(0xFFFFD866), glow = Color(0xFFFFC83D), dauber = Color(0xFFFFC83D), onDauber = Color(0xFF231A00))
    } else {
        WinGold(border = Color(0xFFA87400), glow = Color(0xFFFFB300), dauber = Color(0xFFFFC83D), onDauber = Color(0xFF231A00))
    }

/**
 * One clock for every glowing Cell on screen: [phase] goes 0 → 1 and repeats, or stays still when [animated] is
 * false. Cells read it only while drawing, so the glow never recomposes a Card (spec 013 AC-22).
 */
@Stable
internal class WinGlowClock(val phase: State<Float>, val animated: Boolean)

private val LocalWinGlowClock = staticCompositionLocalOf<WinGlowClock?> { null }

/**
 * Runs the glow's clock for [content] while [active] (some Card has a win), and keeps it still when the system asks
 * for reduced motion (spec 013 AC-20). Without a win nothing animates, so Play costs nothing extra.
 */
@Composable
internal fun WinGlowProvider(active: Boolean, content: @Composable () -> Unit) {
    val animated = active && !isReducedMotion()
    val phase: State<Float> = if (animated) {
        rememberInfiniteTransition(label = "winGlow").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(GLOW_PERIOD_MS, easing = LinearEasing), RepeatMode.Restart),
            label = "winGlowPhase",
        )
    } else {
        remember { mutableFloatStateOf(STILL_PHASE) }
    }
    // Remembered: a new clock would change the local and recompose all of Play on every state change.
    val clock = remember(phase, animated) { WinGlowClock(phase, animated) }
    CompositionLocalProvider(LocalWinGlowClock provides clock, content = content)
}

/** The clock of the nearest [WinGlowProvider], or a still one. */
@Composable
internal fun winGlowClock(): WinGlowClock =
    LocalWinGlowClock.current ?: remember { WinGlowClock(mutableFloatStateOf(STILL_PHASE), animated = false) }

/**
 * Draws a won Cell's glow around it and, when animated on a full-size Card, a small sparkle that comes and goes.
 * The halo stays within [gap], the space between Cells, so it never paints over a neighbour. [seed] (the Cell's
 * index) spreads the sparkles over the shape, so the Cells don't all flash at once. Its own layer means only the
 * glowing Cells redraw on each frame (AC-22).
 */
internal fun Modifier.winGlow(clock: WinGlowClock, gold: WinGold, cornerRadius: Dp, gap: Dp, seed: Int, sparkles: Boolean): Modifier =
    graphicsLayer().drawBehind {
        val p = clock.phase.value
        val pulse = if (clock.animated) 0.75f + 0.25f * sin(2f * PI.toFloat() * p) else 0.9f
        val radius = cornerRadius.toPx()
        // A soft neon halo: three widening strokes, fainter outward. The outer edge is 7/6 of the spread.
        val spread = gap.toPx() * 6f / 7f
        val width = spread / GLOW_RINGS
        for (ring in 1..GLOW_RINGS) {
            val offset = spread * ring / GLOW_RINGS
            drawRoundRect(
                color = gold.glow.copy(alpha = pulse * (0.95f - 0.28f * ring)),
                topLeft = Offset(-offset, -offset),
                size = Size(size.width + 2 * offset, size.height + 2 * offset),
                cornerRadius = CornerRadius(radius + offset),
                style = Stroke(width = width),
            )
        }
    }.drawWithContent {
        drawContent()
        if (!sparkles || !clock.animated) return@drawWithContent
        val p = (clock.phase.value + seed * SPARKLE_OFFSET) % 1f
        val alpha = max(0f, sin(2f * PI.toFloat() * p))
        if (alpha > 0f) {
            // In the top-right corner, clear of the number in the middle and inside the Cell.
            val outer = size.minDimension * SPARKLE_FRACTION
            val center = Offset(size.width - outer - SPARKLE_INSET.toPx(), outer + SPARKLE_INSET.toPx())
            val radius = outer * (0.6f + 0.4f * alpha)
            // A gold edge keeps the white star visible on the gold dauber.
            sparkle(center, radius, gold.border.copy(alpha = alpha))
            sparkle(center, radius * 0.8f, Color.White.copy(alpha = alpha))
        }
    }

/** A four-point star. */
private fun DrawScope.sparkle(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path, color)
}

/** True when the system asks for less motion: Android's "Remove animations" (spec 013 AC-20). */
@Composable
internal expect fun isReducedMotion(): Boolean

private const val GLOW_PERIOD_MS = 1800
private const val STILL_PHASE = 0.25f
private const val GLOW_RINGS = 3
private const val SPARKLE_FRACTION = 0.15f
private val SPARKLE_INSET = 2.dp
private const val SPARKLE_OFFSET = 0.137f
