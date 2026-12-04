package io.github.boulea7.slidespace.ui.audience

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.boulea7.slidespace.domain.NormalizedPoint

/**
 * W1 laser pointer overlay (WP9 / SPEC §3.6.2, acceptance #8).
 *
 * Maps the shared [NormalizedPoint] (top-left origin, 0..1) onto the canvas
 * pixels and draws exactly ONE dot per frame:
 * - a 12 dp soft halo built from a [Brush.radialGradient] in the selected laser
 *   colour (settings three-way: brand teal `#12B5AC`, warm red `#D24B5E`,
 *   amber `#B97E1F`);
 * - a 2 dp solid core in the same token colour, drawn last so the centre
 *   pixel always hits the frozen token colour (the screenshot pixel gate
 *   samples it).
 *
 * Intensity states (shape + colour double-encode the tool):
 * - aiming (controller ray / gaze landing, [active] = false): the dot is a
 *   40% alpha aim mark;
 * - locked ([active] = true, trigger/pinch held or the keyboard L move hold):
 *   the dot is fully bright;
 * - after a hold is released the last point is retained and the dot fades out
 *   over [RELEASE_FADE_MS] (3 s) via [Animatable]. With [reduceMotion] the
 *   animation is skipped and the dot renders as a static aim mark.
 *
 * The composable is pure Compose (no Spatial container API), so Roborazzi
 * renders it directly and the pixel assertions in LaserCanvasScreenshotTest
 * exercise the real draw tree.
 */
@Composable
fun LaserCanvas(
    point: NormalizedPoint?,
    colorArgb: Long,
    active: Boolean,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
) {
    val density = LocalDensity.current
    val glowRadiusPx = with(density) { GLOW_RADIUS_DP.dp.toPx() }
    val coreRadiusPx = with(density) { CORE_RADIUS_DP.dp.toPx() }
    val tokenColor = Color(colorArgb)

    // Keep the last non-null landing point so the release fade can play at the
    // final position even if the state point is cleared.
    var displayedPoint by remember { mutableStateOf(point) }
    LaunchedEffect(point) {
        if (point != null) displayedPoint = point
    }

    val intensity = remember { Animatable(if (active) FULL_INTENSITY else AIM_INTENSITY) }
    val wasActive = remember { booleanArrayOf(active) }
    LaunchedEffect(active, reduceMotion) {
        if (active) {
            intensity.snapTo(FULL_INTENSITY)
            wasActive[0] = true
        } else if (wasActive[0]) {
            // Falling edge of a lock/hold: retain the dot and fade it out.
            wasActive[0] = false
            if (reduceMotion) {
                intensity.snapTo(AIM_INTENSITY)
            } else {
                intensity.animateTo(
                    targetValue = FADED_INTENSITY,
                    animationSpec = tween(durationMillis = LASER_RELEASE_FADE_MS, easing = LinearEasing),
                )
            }
        } else {
            intensity.snapTo(AIM_INTENSITY)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val target = displayedPoint ?: return@Canvas
        val center = Offset(
            x = (target.x * size.width).toFloat(),
            y = (target.y * size.height).toFloat(),
        )
        val alpha = intensity.value.coerceIn(0f, 1f)
        drawLaserDot(
            center = center,
            color = tokenColor,
            alpha = alpha,
            glowRadiusPx = glowRadiusPx,
            coreRadiusPx = coreRadiusPx,
        )
    }
}

/** Draw the single halo + solid core laser dot at [center]. */
internal fun DrawScope.drawLaserDot(
    center: Offset,
    color: Color,
    alpha: Float,
    glowRadiusPx: Float,
    coreRadiusPx: Float,
) {
    if (alpha <= 0.01f) return
    // 12 dp soft radial halo: saturated token at the core edge fading to fully
    // transparent at the halo radius.
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to color.copy(alpha = (GLOW_CORE_ALPHA * alpha).coerceIn(0f, 1f)),
                0.35f to color.copy(alpha = (GLOW_MID_ALPHA * alpha).coerceIn(0f, 1f)),
                1.00f to color.copy(alpha = 0f),
            ),
            center = center,
            radius = glowRadiusPx,
        ),
        radius = glowRadiusPx,
        center = center,
    )
    // 2 dp solid core in the exact token colour (alpha follows intensity).
    drawCircle(
        color = color.copy(alpha = alpha.coerceIn(0f, 1f)),
        radius = coreRadiusPx,
        center = center,
    )
}

private const val GLOW_RADIUS_DP: Int = 12
private const val CORE_RADIUS_DP: Int = 2

private const val FULL_INTENSITY: Float = 1f
private const val AIM_INTENSITY: Float = 0.4f
private const val FADED_INTENSITY: Float = 0f

private const val GLOW_CORE_ALPHA: Float = 0.55f
private const val GLOW_MID_ALPHA: Float = 0.22f

/** Release fade duration in milliseconds (SPEC: retain 3 s then fade). */
const val LASER_RELEASE_FADE_MS: Int = 3_000
