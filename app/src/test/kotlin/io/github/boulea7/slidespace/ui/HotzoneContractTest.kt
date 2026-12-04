package io.github.boulea7.slidespace.ui

import io.github.boulea7.slidespace.support.SourceFiles
import io.github.boulea7.slidespace.tokens.SlideTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP7 canvas hot-zone geometry contract (task WP7 / SPEC 4.3): the left and
 * right flip zones are each exactly 12% of the 16:9 canvas width, full height
 * with a 60dp minimum, and the central pointer slot is 76% (the three regions
 * partition the canvas). The gesture/semantics/pointer-mapping wiring is
 * locked at source level; runtime hit testing is left to the device/soak pass.
 */
class HotzoneContractTest {

    @Test
    fun frozenFractionsPartitionTheCanvas() {
        assertEquals(0.12f, SlideTokens.FlipHotZoneFraction, 1e-6f)
        assertEquals(0.76f, SlideTokens.PointerOverlayFraction, 1e-6f)
        assertEquals(
            1.0f,
            2f * SlideTokens.FlipHotZoneFraction + SlideTokens.PointerOverlayFraction,
            1e-6f,
        )
        assertEquals(60f, SlideTokens.HitMin.value, 1e-6f)
    }

    @Test
    fun slideCanvasUsesFractionTokenGesturesSemanticsAndPointerMath() {
        val canvas = SourceFiles.mainFile("kotlin/io/github/boulea7/slidespace/ui/audience/SlideCanvas.kt")
            .readText(Charsets.UTF_8)

        // Both side zones derive their width from the frozen 0.12 token.
        assertTrue("canvas must size hot zones with FlipHotZoneFraction",
            canvas.contains("canvasWidth * SlideTokens.FlipHotZoneFraction"))
        // Central slot uses the 0.76 token.
        assertTrue("canvas must reserve the 76% pointer overlay slot",
            canvas.contains("canvasWidth * SlideTokens.PointerOverlayFraction"))
        // Strict 16:9 fit without cropping.
        assertTrue("canvas must fit a 16:9 rectangle via BoxWithConstraints",
            canvas.contains("BoxWithConstraints"))
        assertTrue("canvas aspect must be 16/9", canvas.contains("16f / 9f"))
        // Tap gesture + accessibility action.
        assertTrue("hot zone must use detectTapGestures", canvas.contains("detectTapGestures"))
        assertTrue("hot zone must expose semantics onClick action", canvas.contains("onClick(label = actionLabel)"))
        assertTrue("hot zone must carry the localized prev a11y key", canvas.contains("copy.canvasPrevA11y"))
        assertTrue("hot zone must carry the localized next a11y key", canvas.contains("copy.canvasNextA11y"))
        // Hover glass highlight + spatial hover effect.
        assertTrue("hot zone must collect hover state", canvas.contains("collectIsHoveredAsState"))
        assertTrue("hot zone must apply spatialHoverEffect", canvas.contains("spatialHoverEffect()"))
        // ≥60dp height floor.
        assertTrue("hot zone must enforce HitMin height", canvas.contains("heightIn(min = SlideTokens.HitMin)"))
        // Pointer position mapped through the pure PointerMath helper.
        assertTrue("center slot must map pointers via PointerMath.pointerToNormalized",
            canvas.contains("PointerMath.pointerToNormalized"))
    }

    @Test
    fun controlsUseAtLeast60dpTargetsAnd16dpGaps() {
        val controls = SourceFiles.mainFile("kotlin/io/github/boulea7/slidespace/ui/audience/AudienceControls.kt")
            .readText(Charsets.UTF_8)
        assertTrue("control capsule must use GapMin (16dp) spacing", controls.contains("Arrangement.spacedBy(SlideTokens.GapMin)"))
        assertTrue("control buttons must be SlideIconButton (64 visual / 60 target)",
            controls.contains("SlideIconButton("))
        // The capsule must expose the page indicator and both tool toggles.
        assertTrue("capsule must render the page indicator", controls.contains("copy.pageIndicator"))
        assertTrue("capsule must render the laser tool", controls.contains("copy.laserTool"))
        assertTrue("capsule must render the spotlight tool", controls.contains("copy.spotlightTool"))
        assertTrue("capsule must render the shared timer", controls.contains("SlideTimeFormat.formatMmSs"))
    }
}
