package io.github.boulea7.slidespace.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin contract tests for [RenderWidthPolicy] (task WP6). Machine
 * independent: no Android framework, no timing.
 *
 * The policy buckets the requested canvas physical width down to the 128 px
 * resize quantum first (coalescing drag-resize requests, SPEC 3.5.4) and then
 * clamps to the orientation budget (landscape 1920 / portrait 1440, hard
 * rule 5); thumbnails are fixed 320 / next-preview 360.
 */
class RenderWidthPolicyTest {

    @Test
    fun a4PortraitAt1280CanvasStays1280OnQuantum() {
        // A4 points 595x842 is portrait; 1280 is already 10 * 128.
        val width = RenderWidthPolicy.renderWidth(
            pageWidthPt = 595,
            pageHeightPt = 842,
            canvasPhysicalWidthPx = 1280,
        )
        assertEquals(1280, width)
        assertEquals(1280, width / RenderWidthPolicy.QUANTUM * RenderWidthPolicy.QUANTUM)
    }

    @Test
    fun landscapeAt2560CanvasCapsTo1920() {
        // 16:9 landscape page (960x540) on a 2560 px physical canvas.
        val width = RenderWidthPolicy.renderWidth(
            pageWidthPt = 960,
            pageHeightPt = 540,
            canvasPhysicalWidthPx = 2560,
        )
        assertEquals(RenderWidthPolicy.PAGE_MAX_WIDTH, width)
        assertEquals(1920, width)
    }

    @Test
    fun portraitAtLargeCanvasCapsTo1440() {
        // Portrait A4 on a large canvas: the 1440 portrait cap binds after the
        // 128 px bucket (2560 buckets to 2560, then clamps to 1440).
        val width = RenderWidthPolicy.renderWidth(
            pageWidthPt = 595,
            pageHeightPt = 842,
            canvasPhysicalWidthPx = 2560,
        )
        assertEquals(RenderWidthPolicy.PORTRAIT_MAX_WIDTH, width)
        assertEquals(1440, width)
        assertTrue("portrait width must never exceed 1440", width <= RenderWidthPolicy.PORTRAIT_MAX_WIDTH)
    }

    @Test
    fun quantumBucketsIntermediateCanvasWidths() {
        // 1500 -> floor to 1408 (11 * 128); landscape cap 1920 does not bind.
        assertEquals(
            1408,
            RenderWidthPolicy.renderWidth(960, 540, canvasPhysicalWidthPx = 1500),
        )
        // 1499 -> 1408 as well (same resize bucket).
        assertEquals(
            1408,
            RenderWidthPolicy.renderWidth(960, 540, canvasPhysicalWidthPx = 1499),
        )
        // 1536 is exactly 12 * 128.
        assertEquals(
            1536,
            RenderWidthPolicy.renderWidth(960, 540, canvasPhysicalWidthPx = 1536),
        )
    }

    @Test
    fun portraitBucketThenCapNeverExceeds1440() {
        // A mid canvas whose bucketed width is above the portrait cap clamps.
        val width = RenderWidthPolicy.renderWidth(595, 842, canvasPhysicalWidthPx = 2000)
        assertEquals(1440, width)
        assertTrue(width <= 1440)
    }

    @Test
    fun thumbnailsUseFixedWidths() {
        assertEquals(
            RenderWidthPolicy.THUMB_WIDTH,
            RenderWidthPolicy.renderWidth(960, 540, 2560, wantThumb = true),
        )
        assertEquals(
            320,
            RenderWidthPolicy.renderWidth(595, 842, 1280, wantThumb = true),
        )
        assertEquals(
            RenderWidthPolicy.NEXT_THUMB_WIDTH,
            RenderWidthPolicy.renderWidth(960, 540, 2560, wantThumb = true, nextThumb = true),
        )
        assertEquals(
            360,
            RenderWidthPolicy.renderWidth(595, 842, 1280, wantThumb = true, nextThumb = true),
        )
        // Thumb widths ignore the canvas budget and orientation.
        assertEquals(320, RenderWidthPolicy.renderWidth(960, 540, 100, wantThumb = true))
    }

    @Test
    fun renderHeightIsProportionalAndAtLeastOne() {
        // 16:9 at width 1920 -> 1080.
        assertEquals(
            1080,
            RenderWidthPolicy.renderHeight(widthPx = 1920, pageWidthPt = 960, pageHeightPt = 540),
        )
        // A4 portrait at width 1280 -> 1280 * 842 / 595 = 1811 (integer).
        assertEquals(
            1811,
            RenderWidthPolicy.renderHeight(widthPx = 1280, pageWidthPt = 595, pageHeightPt = 842),
        )
        // Degenerate tiny dimensions still yield >= 1.
        assertEquals(1, RenderWidthPolicy.renderHeight(widthPx = 1, pageWidthPt = 100_000, pageHeightPt = 1))
        assertEquals(1, RenderWidthPolicy.renderHeight(widthPx = 10, pageWidthPt = 0, pageHeightPt = 10))
    }

    @Test
    fun constantsMatchFrozenBudgets() {
        assertEquals(1920, RenderWidthPolicy.PAGE_MAX_WIDTH)
        assertEquals(1440, RenderWidthPolicy.PORTRAIT_MAX_WIDTH)
        assertEquals(320, RenderWidthPolicy.THUMB_WIDTH)
        assertEquals(360, RenderWidthPolicy.NEXT_THUMB_WIDTH)
        assertEquals(128, RenderWidthPolicy.QUANTUM)
    }
}
