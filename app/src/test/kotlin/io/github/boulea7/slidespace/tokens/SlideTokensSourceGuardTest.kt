package io.github.boulea7.slidespace.tokens

import io.github.boulea7.slidespace.support.SourceFiles
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source guard for the frozen SlideSpace white-liquid-glass token system.
 *
 * The visual hard rules (deep teal brand ink + white text for primary/selected
 * states; translucent white glass; no near-black fill) are locked as literal
 * source values so an accidental token drift fails the JVM build even before
 * the Roborazzi visual review. Runtime colour assertions live with the
 * screenshot tests in later packages.
 */
class SlideTokensSourceGuardTest {

    private val src: String =
        SourceFiles.readMain("kotlin/io/github/boulea7/slidespace/tokens/SlideTokens.kt")

    @Test
    fun brandInkAndWhiteTextValuesAreFrozen() {
        // Primary / selected solid fill: deep teal brand ink, never near-black.
        assertContains("val BrandInk: Color = Color(0xFF0B534D)")
        assertContains("val BrandInkStrong: Color = Color(0xFF083F3B)")
        assertContains("val InkOnBrand: Color = Color(0xFFFFFFFF)")
        // Body ink is a deep teal-charcoal used for TEXT only.
        assertContains("val Ink1: Color = Color(0xFF172A28)")
    }

    @Test
    fun paperAndGlassWhitesAreFrozen() {
        assertContains("val Paper0: Color = Color(0xFFF2F7F7)")
        assertContains("val Paper1: Color = Color(0xFFF8FCFC)")
        assertContains("val Paper2: Color = Color(0xFFFFFFFF)")
        assertContains("val CanvasPaper: Color = Color(0xFFFFFFFF)")
        assertContains("val GlassWindow: Color = Color(0xE8FFFFFF)")
        assertContains("val GlassStrong: Color = Color(0xF5FFFFFF)")
        assertContains("val GlassCard: Color = Color(0xCCFFFFFF)")
        assertContains("val GlassPlate: Color = Color(0x99FFFFFF)")
        assertContains("val GlassPill: Color = Color(0xB3FFFFFF)")
        assertContains("val GlassInput: Color = Color(0xD9FFFFFF)")
        // White veil and neutral spotlight dim are white-glass, not black.
        assertContains("val BlankVeilFill: Color = Color(0xD1FFFFFF)")
        assertContains("val SpotOutsideGlass: Color = Color(0x8CF4F6FA)")
    }

    @Test
    fun hairlineAndTrackUseLightBrandInkAlpha() {
        assertContains("val Hairline: Color = Color(0x140B3F3B)")
        assertContains("val HairlineStrong: Color = Color(0x260B3F3B)")
        assertContains("val Track: Color = Color(0x1A0B3F3B)")
    }

    @Test
    fun laserAndStatusPaletteIsFrozen() {
        assertContains("val LaserCyan: Color = Color(0xFF12B5AC)")
        assertContains("val LaserCyanInk: Color = Color(0xFF0B6E69)")
        assertContains("val LaserCyanGlow: Color = Color(0xFF37E0D6)")
        assertContains("val LaserRed: Color = Color(0xFFD24B5E)")
        assertContains("val LaserRedInk: Color = Color(0xFFA83346)")
        assertContains("val LaserAmber: Color = Color(0xFFB97E1F)")
        assertContains("val LaserAmberInk: Color = Color(0xFF8A5A12)")
        assertContains("val Success: Color = Color(0xFF3F7A5B)")
        assertContains("val OvertimeRed: Color = Color(0xFFD24B5E)")
    }

    @Test
    fun ergonomicGeometryAndWindowSizesAreFrozen() {
        assertContains("val HitMin: Dp = 60.dp")
        assertContains("val HitExpand: Dp = 6.dp")
        assertContains("val GapMin: Dp = 16.dp")
        assertContains("val DestructiveGap: Dp = 24.dp")
        assertContains("val W1Width: Dp = 1280.dp")
        assertContains("val W1Height: Dp = 720.dp")
        assertContains("val W1MinWidth: Dp = 960.dp")
        assertContains("val W1MinHeight: Dp = 540.dp")
        assertContains("val PresenterWidth: Dp = 1000.dp")
        assertContains("val PresenterHeight: Dp = 760.dp")
        assertContains("val SubwindowWidth: Dp = 380.dp")
        assertContains("val RadiusWindow: Dp = 32.dp")
        assertContains("val RadiusPanel: Dp = 24.dp")
        assertContains("val RadiusRow: Dp = 18.dp")
        assertContains("val RadiusControl: Dp = 16.dp")
        assertContains("val RadiusIcon: Dp = 14.dp")
        assertContains("val RadiusTile: Dp = 15.dp")
        assertContains("val RadiusPill: Dp = 999.dp")
        assertContains("val RimWidth: Dp = 1.5.dp")
    }

    @Test
    fun typeScaleAndMotionAreFrozen() {
        assertContains("val HeroSize = 40.sp")
        assertContains("val DisplaySize = 34.sp")
        assertContains("val TitleSize = 24.sp")
        assertContains("val SectionSize = 20.sp")
        assertContains("val CardTitleSize = 19.sp")
        assertContains("val BodySize = 17.sp")
        assertContains("val BodySmSize = 15.sp")
        assertContains("val MetaSize = 14.sp")
        assertContains("val CaptionSize = 12.sp")
        assertContains("const val FADE_MS: Int = 180")
        assertTrue(src.contains("fun <T> contentSpring()"))
    }

    @Test
    fun glassModifiersExistWithRequiredContract() {
        assertTrue(src.contains("fun Modifier.slideHitTarget()"))
        assertTrue(src.contains("fun Modifier.slideGlassSurface("))
        assertTrue(src.contains("shape: Shape = RoundedCornerShape(SlideTokens.RadiusPanel)"))
        assertTrue(src.contains("fill: Color = SlideTokens.GlassCard"))
        assertTrue(src.contains("opaque: Boolean = false"))
        assertTrue(src.contains("rim: Brush = SlideTokens.EdgeLight"))
        assertTrue(src.contains("faceLight: Brush = SlideTokens.FaceLight"))
        assertTrue(src.contains("elevation: Dp = SlideTokens.ShadowPanelElevation"))
    }

    @Test
    fun tokensContainNoNearBlackFill() {
        assertFalse("SlideTokens must not define 0xFF000000", src.contains("0xFF000000"))
        assertFalse("SlideTokens must not use Color.Black", src.contains("Color.Black"))
        // No literal black hex in any casing.
        assertFalse(
            "SlideTokens must not contain a pure-black color literal",
            Regex("0xff000000", RegexOption.IGNORE_CASE).containsMatchIn(src),
        )
    }

    private fun assertContains(expected: String) {
        assertTrue("SlideTokens.kt must contain: $expected", src.contains(expected))
    }
}
