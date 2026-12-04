package io.github.boulea7.slidespace.ui.audience

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.boulea7.slidespace.app.SlideSettings
import io.github.boulea7.slidespace.domain.NormalizedPoint
import io.github.boulea7.slidespace.tokens.SlideTokens

/**
 * W1 spotlight overlay (WP9 / SPEC §3.6.3, acceptance #8).
 *
 * The circle centre is the shared [NormalizedPoint]; its radius is
 * `radiusPx = radiusFraction * canvasWidth` (ρ is a fraction of the canvas
 * WIDTH, settings clamp 0.08..0.25, default 0.14).
 *
 * The dimming layer is ONE [Path] covering the whole canvas with an EvenOdd
 * hole cut for the circle and filled with [SlideTokens.SpotOutsideGlass]
 * (`#8CF4F6FA`, neutral cool-white glass at ~55% alpha). Composited over the
 * white page this softens (whitens/dims) everything outside the circle while
 * the inside stays fully bright. A 1 dp light ring marks the circle edge.
 *
 * Hard visual rule: the fill is a light neutral glass with RGB (244,246,250)
 * and never a black mask; even over the darkest brand-ink page pixels the
 * composited result keeps every channel well above zero (locked by
 * SpotlightCanvasScreenshotTest's no-pure-black pixel gate).
 *
 * Pure Compose only, so Roborazzi renders the real tree.
 */
@Composable
fun SpotlightCanvas(
    center: NormalizedPoint?,
    radiusFraction: Double,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val ringWidthPx = with(density) { RING_WIDTH_DP.dp.toPx() }
    val ringColor = Color(0xE6FFFFFF)

    Canvas(modifier = modifier.fillMaxSize()) {
        val c = center ?: NormalizedPoint.CENTER
        val centerPx = Offset(
            x = (c.x * size.width).toFloat(),
            y = (c.y * size.height).toFloat(),
        )
        val radiusPx = (radiusFraction.coerceIn(
            SlideSettings.MIN_SPOT_RADIUS,
            SlideSettings.MAX_SPOT_RADIUS,
        ) * size.width).toFloat().coerceAtLeast(1f)

        // Whole-canvas rectangle with the spotlight circle cut out (EvenOdd).
        val dimPath = Path().apply {
            addRect(Rect(0f, 0f, size.width, size.height))
            addOval(
                Rect(
                    left = centerPx.x - radiusPx,
                    top = centerPx.y - radiusPx,
                    right = centerPx.x + radiusPx,
                    bottom = centerPx.y + radiusPx,
                ),
            )
            fillType = PathFillType.EvenOdd
        }
        drawPath(path = dimPath, color = SlideTokens.SpotOutsideGlass)

        // 1 dp shallow light ring around the lit circle.
        drawCircle(
            color = ringColor,
            radius = radiusPx,
            center = centerPx,
            style = Stroke(width = ringWidthPx),
        )
    }
}

private const val RING_WIDTH_DP: Int = 1
