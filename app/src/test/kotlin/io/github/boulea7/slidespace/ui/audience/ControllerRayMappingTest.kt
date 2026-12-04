package io.github.boulea7.slidespace.ui.audience

import io.github.boulea7.slidespace.domain.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * WP9 platform ray adapter contract (SPEC §3.6.1): the raw SDK-style ray path
 * and the overlay-slot coordinate mapping delegate to the pure PointerMath
 * geometry and stay safe (null) for parallel/backward rays. The
 * LayoutCoordinates transform overload is compile-checked and exercised by the
 * Roborazzi window frames; this class locks the numeric mapping on the JVM.
 */
class ControllerRayMappingTest {

    private val cw = 1280f
    private val ch = 720f

    @Test
    fun rayThroughCanvasCornersMapsToNormalizedCorners() {
        // Ray origin just in front of the plane at each corner pixel, direction
        // straight along +z toward the z=0 canvas plane.
        val cases = listOf(
            Triple(0.0, 0.0, 0.0 to 0.0),
            Triple(cw.toDouble(), 0.0, 1.0 to 0.0),
            Triple(0.0, ch.toDouble(), 0.0 to 1.0),
            Triple(cw.toDouble(), ch.toDouble(), 1.0 to 1.0),
        )
        for ((hitX, hitY, expected) in cases) {
            val point = ControllerRayMapping.rayToCanvasNormalized(
                origin = Vec3(hitX, hitY, -100.0),
                direction = Vec3(0.0, 0.0, 1.0),
                canvasWidthPx = cw,
                canvasHeightPx = ch,
            )
            assertNotNull("ray to ($hitX,$hitY) must intersect", point)
            assertEquals(expected.first, point!!.x, 1e-6)
            assertEquals(expected.second, point.y, 1e-6)
        }
    }

    @Test
    fun rayThroughCentreMapsToCentre() {
        val point = ControllerRayMapping.rayToCanvasNormalized(
            origin = Vec3(cw / 2.0, ch / 2.0, -50.0),
            direction = Vec3(0.0, 0.0, 1.0),
            canvasWidthPx = cw,
            canvasHeightPx = ch,
        )
        assertNotNull(point)
        assertEquals(0.5, point!!.x, 1e-9)
        assertEquals(0.5, point.y, 1e-9)
    }

    @Test
    fun parallelAndBackwardRaysReturnNull() {
        assertNull(
            ControllerRayMapping.rayToCanvasNormalized(
                origin = Vec3(10.0, 10.0, 0.0),
                direction = Vec3(1.0, 0.0, 0.0),
                canvasWidthPx = cw,
                canvasHeightPx = ch,
            ),
        )
        assertNull(
            ControllerRayMapping.rayToCanvasNormalized(
                origin = Vec3(640.0, 360.0, 100.0),
                direction = Vec3(0.0, 0.0, 1.0), // hits z=0 behind the origin
                canvasWidthPx = cw,
                canvasHeightPx = ch,
            ),
        )
    }

    @Test
    fun overlaySlotMappingAddsLeftHotZoneInsetAndClamps() {
        // Central slot is 76% wide centred in a 1280px canvas; side inset = 12% = 153.6px.
        val sideInset = cw * 0.12f
        val centre = ControllerRayMapping.overlaySlotToCanvasNormalized(
            slotLocalXPx = (cw * 0.76f) / 2f, // slot centre local x
            slotLocalYPx = ch / 2f,
            sideInsetPx = sideInset,
            canvasWidthPx = cw,
            canvasHeightPx = ch,
        )
        assertNotNull(centre)
        // slot centre + inset == canvas centre.
        assertEquals(0.5, centre!!.x, 1e-5)
        assertEquals(0.5, centre.y, 1e-9)

        // Slot left edge maps to the 12% boundary; slot right edge to 88%.
        val left = ControllerRayMapping.overlaySlotToCanvasNormalized(
            slotLocalXPx = 0f,
            slotLocalYPx = 0f,
            sideInsetPx = sideInset,
            canvasWidthPx = cw,
            canvasHeightPx = ch,
        )
        assertEquals(0.12, left!!.x, 1e-5)
        val right = ControllerRayMapping.overlaySlotToCanvasNormalized(
            slotLocalXPx = cw * 0.76f,
            slotLocalYPx = ch,
            sideInsetPx = sideInset,
            canvasWidthPx = cw,
            canvasHeightPx = ch,
        )
        assertEquals(0.88, right!!.x, 1e-5)
    }
}
