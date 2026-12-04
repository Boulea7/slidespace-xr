package io.github.boulea7.slidespace.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contract tests for [PointerMath] / [NormalizedPoint] (SPEC 5.9 / 11.1):
 * four-corner and centre mappings within 1e-9, out-of-range clamping,
 * constructed-ray plane intersections, parallel/backward nulls, and
 * consistency between the local and world-space formulas.
 */
class PointerMathTest {

    private val eps = 1e-9

    // ---- Compose pointer path -------------------------------------------------

    @Test
    fun pointerMapsFourCornersAndCenter() {
        val cw = 100.0
        val ch = 100.0
        assertEquals(NormalizedPoint(0.0, 0.0), PointerMath.pointerToNormalized(0.0, 0.0, cw, ch))
        assertEquals(NormalizedPoint(1.0, 0.0), PointerMath.pointerToNormalized(cw, 0.0, cw, ch))
        assertEquals(NormalizedPoint(0.0, 1.0), PointerMath.pointerToNormalized(0.0, ch, cw, ch))
        assertEquals(NormalizedPoint(1.0, 1.0), PointerMath.pointerToNormalized(cw, ch, cw, ch))

        val center = PointerMath.pointerToNormalized(50.0, 50.0, cw, ch)
        assertEquals(0.5, center.x, eps)
        assertEquals(0.5, center.y, eps)
        assertEquals(NormalizedPoint.CENTER, center)
    }

    @Test
    fun pointerClampsOutOfRangeCoordinates() {
        val cw = 100.0
        val ch = 100.0
        val topRightOverflow = PointerMath.pointerToNormalized(150.0, -20.0, cw, ch)
        assertEquals(1.0, topRightOverflow.x, 0.0)
        assertEquals(0.0, topRightOverflow.y, 0.0)

        val bottomLeftOverflow = PointerMath.pointerToNormalized(-50.0, 150.0, cw, ch)
        assertEquals(0.0, bottomLeftOverflow.x, 0.0)
        assertEquals(1.0, bottomLeftOverflow.y, 0.0)
    }

    // ---- Ray / plane ----------------------------------------------------------

    @Test
    fun rayToPlaneComputesIntersection() {
        val hit = PointerMath.rayToPlane(
            origin = Vec3(1.0, 2.0, 10.0),
            direction = Vec3(0.2, 0.3, -1.0),
            planeZ = 0.0,
        )
        requireNotNull(hit)
        assertEquals(3.0, hit.x, eps)
        assertEquals(5.0, hit.y, eps)
        assertEquals(0.0, hit.z, eps)
    }

    @Test
    fun rayToPlaneReturnsNullForParallelRay() {
        assertNull(
            PointerMath.rayToPlane(
                origin = Vec3(0.0, 0.0, 5.0),
                direction = Vec3(1.0, 0.0, 0.0),
            ),
        )
    }

    @Test
    fun rayToPlaneReturnsNullForBackwardHit() {
        // Origin behind the plane, direction pointing further away.
        assertNull(
            PointerMath.rayToPlane(
                origin = Vec3(0.0, 0.0, -10.0),
                direction = Vec3(0.0, 0.0, -1.0),
            ),
        )
        // Origin in front but direction away from the plane.
        assertNull(
            PointerMath.rayToPlane(
                origin = Vec3(0.0, 0.0, 10.0),
                direction = Vec3(0.0, 0.0, 1.0),
            ),
        )
    }

    @Test
    fun rayToNormalizedMapsCornersAndCenter() {
        val cw = 1280.0
        val ch = 720.0
        val towardPlane = Vec3(0.0, 0.0, -1.0)

        assertEquals(
            NormalizedPoint(0.0, 0.0),
            PointerMath.rayToNormalized(Vec3(0.0, 0.0, 10.0), towardPlane, cw, ch),
        )
        assertEquals(
            NormalizedPoint(1.0, 1.0),
            PointerMath.rayToNormalized(Vec3(cw, ch, 10.0), towardPlane, cw, ch),
        )
        val center = PointerMath.rayToNormalized(Vec3(cw / 2, ch / 2, 10.0), towardPlane, cw, ch)
        requireNotNull(center)
        assertEquals(0.5, center.x, eps)
        assertEquals(0.5, center.y, eps)
    }

    @Test
    fun rayToNormalizedClampsOffCanvasHit() {
        // Ray hits far outside the rectangle; the point clamps to the edge.
        val point = PointerMath.rayToNormalized(
            origin = Vec3(2000.0, -400.0, 10.0),
            direction = Vec3(0.0, 0.0, -1.0),
            canvasWidth = 1280.0,
            canvasHeight = 720.0,
        )
        requireNotNull(point)
        assertEquals(1.0, point.x, 0.0)
        assertEquals(0.0, point.y, 0.0)
    }

    // ---- World-space formula and cross-formula consistency --------------------

    @Test
    fun worldFormulaMapsCornersAndCenter() {
        val center = Vec3(0.0, 0.0, 0.0)
        val normal = Vec3(0.0, 0.0, 1.0)
        val right = Vec3(1.0, 0.0, 0.0)
        val down = Vec3(0.0, 1.0, 0.0)
        val wm = 1280.0
        val hm = 720.0
        val toward = Vec3(0.0, 0.0, -1.0)

        val topLeft = PointerMath.worldRayToNormalized(
            center, normal, right, down, wm, hm,
            origin = Vec3(-wm / 2, -hm / 2, 1000.0), direction = toward,
        )
        assertEquals(NormalizedPoint(0.0, 0.0), topLeft)

        val bottomRight = PointerMath.worldRayToNormalized(
            center, normal, right, down, wm, hm,
            origin = Vec3(wm / 2, hm / 2, 1000.0), direction = toward,
        )
        assertEquals(NormalizedPoint(1.0, 1.0), bottomRight)

        val mid = PointerMath.worldRayToNormalized(
            center, normal, right, down, wm, hm,
            origin = Vec3(0.0, 0.0, 1000.0), direction = toward,
        )
        assertEquals(NormalizedPoint(0.5, 0.5), mid)
    }

    @Test
    fun worldFormulaReturnsNullForParallelOrBackwardRay() {
        val center = Vec3(0.0, 0.0, 0.0)
        val normal = Vec3(0.0, 0.0, 1.0)
        val right = Vec3(1.0, 0.0, 0.0)
        val down = Vec3(0.0, 1.0, 0.0)

        assertNull(
            PointerMath.worldRayToNormalized(
                center, normal, right, down, 1280.0, 720.0,
                origin = Vec3(0.0, 0.0, 10.0), direction = Vec3(1.0, 0.0, 0.0),
            ),
        )
        assertNull(
            PointerMath.worldRayToNormalized(
                center, normal, right, down, 1280.0, 720.0,
                origin = Vec3(0.0, 0.0, -10.0), direction = Vec3(0.0, 0.0, -1.0),
            ),
        )
    }

    @Test
    fun localAndWorldFormulasAgreeForSamePhysicalRay() {
        val cw = 1280.0
        val ch = 720.0

        // World frame: canvas centre at origin, axes aligned with local axes.
        val worldCenter = Vec3(0.0, 0.0, 0.0)
        val normal = Vec3(0.0, 0.0, 1.0)
        val right = Vec3(1.0, 0.0, 0.0)
        val down = Vec3(0.0, 1.0, 0.0)
        val worldOrigin = Vec3(-200.0, 100.0, 500.0)
        val worldDirection = Vec3(0.05, -0.02, -1.0)

        val world = PointerMath.worldRayToNormalized(
            worldCenter, normal, right, down, cw, ch, worldOrigin, worldDirection,
        )
        requireNotNull(world)
        assertEquals(0.36328125, world.x, eps)
        assertEquals(0.625, world.y, eps)

        // Equivalent local frame (top-left origin): translate by (cw/2, ch/2).
        val localOrigin = Vec3(
            worldOrigin.x + cw / 2,
            worldOrigin.y + ch / 2,
            worldOrigin.z,
        )
        val local = PointerMath.rayToNormalized(
            localOrigin, worldDirection, cw, ch, planeZ = 0.0,
        )
        requireNotNull(local)
        assertEquals(world.x, local.x, eps)
        assertEquals(world.y, local.y, eps)
        assertTrue("mapped point must stay normalized", local.x in 0.0..1.0 && local.y in 0.0..1.0)
    }

    @Test
    fun vec3DotAndNormalizedAreCorrect() {
        val v = Vec3(3.0, 4.0, 0.0)
        assertEquals(5.0, v.length(), eps)
        val n = v.normalized()
        assertEquals(0.6, n.x, eps)
        assertEquals(0.8, n.y, eps)
        assertEquals(1.0, n.length(), eps)
        assertEquals(0.0, Vec3(0.0, 0.0, 0.0).normalized().length(), eps)
    }
}
