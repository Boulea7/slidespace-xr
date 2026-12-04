package io.github.boulea7.slidespace.render

import kotlin.math.min

/**
 * Pure-Kotlin render-width policy (SPEC 5.5 / 3.5.4, hard rule 5, task WP6).
 *
 * All functions are side-effect free and run on the plain JVM (unit tested by
 * `RenderWidthPolicyTest`); [io.github.boulea7.slidespace.render.PdfDeckRenderer]
 * applies them on the single `slidespace-pdf` executor.
 *
 * Width rules:
 * - thumbnails always render at [THUMB_WIDTH] (320 px, W2 thumbnail strip);
 *   the W2 next-page preview uses [NEXT_THUMB_WIDTH] (360 px);
 * - full pages bucket the requested canvas physical width down to the
 *   [QUANTUM] (128 px) grid first — this coalesces rapid window-resize
 *   requests into stable render widths (SPEC 3.5.4) — then clamp to the
 *   orientation budget: landscape [PAGE_MAX_WIDTH] = 1920, portrait
 *   [PORTRAIT_MAX_WIDTH] = 1440 (hard rule 5);
 * - the result is always at least 1 px.
 *
 * Height is derived proportionally from the PDF point dimensions and is also
 * coerced to at least 1 px.
 */
object RenderWidthPolicy {

    /** Maximum full-page render width for landscape pages (px). */
    const val PAGE_MAX_WIDTH: Int = 1920

    /** Maximum full-page render width for portrait pages (px, hard rule 5). */
    const val PORTRAIT_MAX_WIDTH: Int = 1440

    /** Thumbnail strip render width (px, RGB_565). */
    const val THUMB_WIDTH: Int = 320

    /** W2 next-page preview render width (px). */
    const val NEXT_THUMB_WIDTH: Int = 360

    /** Width quantization bucket for resize coalescing (px). */
    const val QUANTUM: Int = 128

    /**
     * Compute the render width in pixels.
     *
     * @param pageWidthPt PDF page width in points (`PdfRenderer.Page.width`).
     * @param pageHeightPt PDF page height in points.
     * @param canvasPhysicalWidthPx available canvas width in physical pixels.
     * @param wantThumb true for the bounded thumbnail cache.
     * @param nextThumb true for the W2 next-page preview (implies [wantThumb]).
     */
    fun renderWidth(
        pageWidthPt: Int,
        pageHeightPt: Int,
        canvasPhysicalWidthPx: Int,
        wantThumb: Boolean = false,
        nextThumb: Boolean = false,
    ): Int {
        if (wantThumb) {
            return if (nextThumb) NEXT_THUMB_WIDTH else THUMB_WIDTH
        }
        val portrait = pageHeightPt > pageWidthPt
        val cap = if (portrait) PORTRAIT_MAX_WIDTH else PAGE_MAX_WIDTH
        val requested = canvasPhysicalWidthPx.coerceAtLeast(1)
        val bucketed = (requested / QUANTUM) * QUANTUM
        return min(bucketed.coerceAtLeast(1), cap).coerceAtLeast(1)
    }

    /** Proportional render height: `w * pageHeightPt / pageWidthPt`, >= 1. */
    fun renderHeight(widthPx: Int, pageWidthPt: Int, pageHeightPt: Int): Int {
        if (pageWidthPt <= 0) return 1
        val height = (widthPx.toLong() * pageHeightPt.toLong() / pageWidthPt.toLong()).toInt()
        return height.coerceAtLeast(1)
    }
}
