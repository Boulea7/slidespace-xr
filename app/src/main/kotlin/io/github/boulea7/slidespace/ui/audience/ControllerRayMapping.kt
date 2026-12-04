package io.github.boulea7.slidespace.ui.audience

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import io.github.boulea7.slidespace.domain.NormalizedPoint
import io.github.boulea7.slidespace.domain.PointerMath
import io.github.boulea7.slidespace.domain.Vec3

/**
 * Platform adaptation for the PICO controller ray -> slide normalized point
 * path (WP9 / SPEC §3.6.1).
 *
 * In the PICO Spatial Compose runtime a controller ray aimed at a Planar
 * window is delivered to the panel as ordinary Compose pointer events, which
 * [SlideCanvas] maps through [PointerMath.pointerToNormalized]. This object
 * closes the remaining two seams the SPEC freezes:
 *
 * 1. a raw SDK-style ray (`O + t*d`) expressed in the canvas pixel-plane
 *    frame goes through the pure [PointerMath.rayToNormalized] geometry;
 * 2. a hit position expressed in another layout coordinate space (the window
 *    root / ray surface) is transformed into the canvas-local pixel space with
 *    [LayoutCoordinates.localPositionOf] (the inverse of the canvas placement
 *    transform) before normalization.
 *
 * Every platform/geometry call is wrapped in `runCatching`: detached
 * coordinates, an unavailable SDK ray or a parallel/backward intersection must
 * never crash the canvas or the 30-minute soak; callers simply keep the last
 * point. All numeric geometry itself stays in the pure domain kernel and is
 * covered by [io.github.boulea7.slidespace.ui.audience.ControllerRayMappingTest].
 */
object ControllerRayMapping {

    /**
     * Map a ray in the canvas pixel-plane frame (plane `z = 0`, rectangle
     * `[0,cw] x [0,ch]`, y down) to a clamped normalized point.
     * Returns null for parallel/backward rays or any platform failure.
     */
    fun rayToCanvasNormalized(
        origin: Vec3,
        direction: Vec3,
        canvasWidthPx: Float,
        canvasHeightPx: Float,
    ): NormalizedPoint? = runCatching {
        PointerMath.rayToNormalized(
            origin = origin,
            direction = direction,
            canvasWidth = canvasWidthPx.toDouble(),
            canvasHeight = canvasHeightPx.toDouble(),
        )
    }.getOrNull()

    /**
     * Transform [positionInSource] from [sourceCoordinates] into the canvas
     * local pixel space via the LayoutCoordinates inverse transform and map
     * it to a normalized point. Returns null when either coordinate is
     * detached or the transform fails.
     */
    fun positionToCanvasNormalized(
        canvasCoordinates: LayoutCoordinates,
        sourceCoordinates: LayoutCoordinates,
        positionInSource: Offset,
        canvasWidthPx: Float,
        canvasHeightPx: Float,
    ): NormalizedPoint? = runCatching {
        val local: Offset = canvasCoordinates.localPositionOf(sourceCoordinates, positionInSource)
        PointerMath.pointerToNormalized(
            px = local.x.toDouble(),
            py = local.y.toDouble(),
            canvasWidth = canvasWidthPx.toDouble(),
            canvasHeight = canvasHeightPx.toDouble(),
        )
    }.getOrNull()

    /**
     * Map a position inside the central pointer-overlay slot to full-canvas
     * normalized coordinates. The slot is centred and inset by one 12% flip
     * hot zone on each side, so [sideInsetPx] is added to the slot-local x.
     * This is the exact mapping the live [SlideCanvas] pointer loop uses.
     */
    fun overlaySlotToCanvasNormalized(
        slotLocalXPx: Float,
        slotLocalYPx: Float,
        sideInsetPx: Float,
        canvasWidthPx: Float,
        canvasHeightPx: Float,
    ): NormalizedPoint? = runCatching {
        PointerMath.pointerToNormalized(
            px = (slotLocalXPx + sideInsetPx).toDouble(),
            py = slotLocalYPx.toDouble(),
            canvasWidth = canvasWidthPx.toDouble(),
            canvasHeight = canvasHeightPx.toDouble(),
        )
    }.getOrNull()
}
