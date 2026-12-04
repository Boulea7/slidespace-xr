package io.github.boulea7.slidespace.domain

/**
 * Normalized slide-canvas coordinate (SPEC section 5.9).
 *
 * Origin is the TOP-LEFT of the 16:9 page canvas; [x] grows right and [y]
 * grows down, both in `[0, 1]`. [CENTER] is the canvas centre used by the
 * laser/spotlight defaults and tests.
 *
 * The data class keeps canonical clamped values (so destructuring and equality
 * see the invariant); construct via [clamped] or let [PointerMath] clamp its
 * outputs.
 */
data class NormalizedPoint(val x: Double, val y: Double) {

    init {
        require(x.isFinite() && y.isFinite()) {
            "NormalizedPoint coordinates must be finite, got x=$x y=$y"
        }
    }

    companion object {
        val CENTER: NormalizedPoint = NormalizedPoint(0.5, 0.5)

        /** Construct a point clamped into `[0,1]` on both axes. */
        fun clamped(x: Double, y: Double): NormalizedPoint =
            NormalizedPoint(x.coerceIn(0.0, 1.0), y.coerceIn(0.0, 1.0))
    }
}
