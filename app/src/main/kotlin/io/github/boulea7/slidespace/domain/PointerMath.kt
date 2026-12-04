package io.github.boulea7.slidespace.domain

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Minimal 3D vector for ray/plane geometry (pure Kotlin, no Android).
 * Used by [PointerMath] for controller/eye rays and the canvas plane.
 */
data class Vec3(val x: Double, val y: Double, val z: Double) {

    operator fun plus(other: Vec3): Vec3 = Vec3(x + other.x, y + other.y, z + other.z)

    operator fun minus(other: Vec3): Vec3 = Vec3(x - other.x, y - other.y, z - other.z)

    operator fun times(scalar: Double): Vec3 = Vec3(x * scalar, y * scalar, z * scalar)

    fun dot(other: Vec3): Double = x * other.x + y * other.y + z * other.z

    fun length(): Double = sqrt(dot(this))

    /** Unit vector; returns [ZERO] for a zero-length vector. */
    fun normalized(): Vec3 {
        val len = length()
        if (len < EPS) return ZERO
        return Vec3(x / len, y / len, z / len)
    }

    companion object {
        const val EPS: Double = 1e-9
        val ZERO: Vec3 = Vec3(0.0, 0.0, 0.0)
    }
}

/**
 * Ray-to-slide coordinate mapping (SPEC section 5.9).
 *
 * All functions are pure and deterministic; the platform/UI layer supplies
 * constructed rays from the controller SDK or Compose pointer positions and
 * consumes the resulting [NormalizedPoint] for the laser/spotlight canvases.
 *
 * Coordinate convention: the canvas plane is `z = planeZ` in the ray's local
 * frame, the rectangle is `[0, canvasWidth] x [0, canvasHeight]` with the
 * origin at the TOP-LEFT and y pointing down.
 */
object PointerMath {

    /** Direction component below which a ray is considered parallel to the plane. */
    const val PLANE_EPS: Double = 1e-6

    /**
     * Intersect ray `O + t*d` with the plane `z = planeZ`.
     *
     * @return the intersection point, or null when the ray is parallel
     *   (`|d.z| < 1e-6`) or the intersection is behind the origin (`t < 0`).
     */
    fun rayToPlane(origin: Vec3, direction: Vec3, planeZ: Double = 0.0): Vec3? {
        if (abs(direction.z) < PLANE_EPS) return null
        val t = (planeZ - origin.z) / direction.z
        if (t < 0.0) return null
        return origin + direction * t
    }

    /**
     * Intersect the ray with the canvas plane and map the hit to a normalized
     * top-left-origin point clamped to `[0,1]`. Null for parallel/backward rays.
     */
    fun rayToNormalized(
        origin: Vec3,
        direction: Vec3,
        canvasWidth: Double,
        canvasHeight: Double,
        planeZ: Double = 0.0,
    ): NormalizedPoint? {
        val hit = rayToPlane(origin, direction, planeZ) ?: return null
        return NormalizedPoint.clamped(hit.x / canvasWidth, hit.y / canvasHeight)
    }

    /**
     * Compose pointer path: map raw canvas-local pixel coordinates
     * `(px, py)` with canvas size `(cw, ch)` to a clamped normalized point.
     */
    fun pointerToNormalized(px: Double, py: Double, canvasWidth: Double, canvasHeight: Double): NormalizedPoint =
        NormalizedPoint.clamped(px / canvasWidth, py / canvasHeight)

    /**
     * Equivalent world-space form (SPEC 5.9): canvas centre [center] (P0),
     * unit viewer-facing normal [normal] (n), in-canvas right [right] (r) and
     * down [down] (vDown) orthonormal vectors, physical width/height
     * [widthM]/[heightM] in metres, and a world ray `O + t*d`.
     *
     * `t = ((P0 - O) . n) / (d . n)`; `Q = O + t*d`;
     * `u = clamp(((Q - P0) . r) / Wm + 0.5, 0, 1)`;
     * `v = clamp(((Q - P0) . vDown) / Hm + 0.5, 0, 1)`.
     *
     * Returns null for a parallel ray (`|d.n| < 1e-6`) or a backward hit.
     */
    fun worldRayToNormalized(
        center: Vec3,
        normal: Vec3,
        right: Vec3,
        down: Vec3,
        widthM: Double,
        heightM: Double,
        origin: Vec3,
        direction: Vec3,
    ): NormalizedPoint? {
        val denominator = direction.dot(normal)
        if (abs(denominator) < PLANE_EPS) return null
        val t = (center - origin).dot(normal) / denominator
        if (t < 0.0) return null
        val q = origin + direction * t
        val relative = q - center
        val u = relative.dot(right) / widthM + 0.5
        val v = relative.dot(down) / heightM + 0.5
        return NormalizedPoint.clamped(u, v)
    }
}
