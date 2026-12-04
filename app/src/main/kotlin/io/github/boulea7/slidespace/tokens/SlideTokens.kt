package io.github.boulea7.slidespace.tokens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.sizeIn

/**
 * SlideSpace "Pure White Liquid Glass" design tokens (SPEC chapter 1 / 4).
 *
 * Hard visual rules locked by [SlideTokensSourceGuardTest]:
 * - primary buttons and selected states use the deep teal brand ink
 *   ([BrandInk] / [BrandInkStrong]) with white text;
 * - thin dividers use light low-alpha brand-ink colours;
 * - glass veils are translucent white, never black;
 * - no near-black fill token exists in this file.
 *
 * All values are frozen for WP1; later work packages consume them instead of
 * introducing ad-hoc colours or sizes.
 */
object SlideTokens {

    // ------------------------------------------------------------------
    // Spacing scale
    // ------------------------------------------------------------------
    val Space4: Dp = 4.dp
    val Space8: Dp = 8.dp
    val Space12: Dp = 12.dp
    val Space16: Dp = 16.dp        // = [GapMin]
    val Space20: Dp = 20.dp
    val Space24: Dp = 24.dp        // = [DestructiveGap]
    val Space32: Dp = 32.dp
    val Space40: Dp = 40.dp
    val Space48: Dp = 48.dp
    val Space64: Dp = 64.dp

    /** Minimum gaze / pinch / controller-ray / keyboard hit target (SP-ERG-001). */
    val HitMin: Dp = 60.dp
    /** Transparent outer expansion so a 48dp visual control reaches 60dp. */
    val HitExpand: Dp = 6.dp
    /** Minimum gap between adjacent controls (SP-ERG-002). */
    val GapMin: Dp = 16.dp
    /** Isolation gap before destructive actions with a confirmation ring. */
    val DestructiveGap: Dp = 24.dp

    // ------------------------------------------------------------------
    // Window geometry (dp; mirrors the Manifest window meta-data)
    // ------------------------------------------------------------------
    /** W1 Audience default 16:9 panel (Manifest MainPlanarWindow 1280x720). */
    val W1Width: Dp = 1280.dp
    val W1Height: Dp = 720.dp
    /** W1 minimum resizable size, still 16:9 fit without cropping pages. */
    val W1MinWidth: Dp = 960.dp
    val W1MinHeight: Dp = 540.dp
    /** W2 Presenter default panel. */
    val PresenterWidth: Dp = 1000.dp
    val PresenterHeight: Dp = 760.dp
    /** Settings Subwindow width (Placement.Right). */
    val SubwindowWidth: Dp = 380.dp

    /** Canvas side flip hot zones occupy 12% of the canvas width each. */
    val FlipHotZoneFraction: Float = 0.12f

    /** Central pointer-overlay slot (WP9 laser/spotlight canvas) occupies 76%. */
    val PointerOverlayFraction: Float = 0.76f

    // ------------------------------------------------------------------
    // Corner radii and rim
    // ------------------------------------------------------------------
    val RadiusWindow: Dp = 32.dp
    val RadiusPanel: Dp = 24.dp
    val RadiusRow: Dp = 18.dp
    val RadiusControl: Dp = 16.dp
    val RadiusIcon: Dp = 14.dp
    val RadiusTile: Dp = 15.dp
    val RadiusPill: Dp = 999.dp
    val RimWidth: Dp = 1.5.dp

    // ------------------------------------------------------------------
    // Paper / canvas whites
    // ------------------------------------------------------------------
    val Paper0: Color = Color(0xFFF2F7F7)   // very light cool paper fallback
    val Paper1: Color = Color(0xFFF8FCFC)   // lightest cool white
    val Paper2: Color = Color(0xFFFFFFFF)   // highest-brightness paper
    /** W1 page canvas background; white PDF pages blend into it seamlessly. */
    val CanvasPaper: Color = Color(0xFFFFFFFF)

    // ------------------------------------------------------------------
    // Ink (text only; never used as a near-black surface fill)
    // ------------------------------------------------------------------
    val Ink1: Color = Color(0xFF172A28)      // primary body text on white
    val Ink2: Color = Color(0xFF3A4F4C)     // secondary text
    val Ink3: Color = Color(0xFF5F726F)     // weak / meta text

    // ------------------------------------------------------------------
    // Brand deep teal ink: primary buttons / selected states + white text
    // ------------------------------------------------------------------
    val BrandInk: Color = Color(0xFF0B534D)        // primary solid fill
    val BrandInkStrong: Color = Color(0xFF083F3B)  // pressed / stronger fill
    val InkOnBrand: Color = Color(0xFFFFFFFF)      // white text on brand ink
    val BrandSoft: Color = Color(0x1F0B534D)       // brand ink at ~12% wash

    // ------------------------------------------------------------------
    // Laser / pointer tool colours (three frozen options)
    // ------------------------------------------------------------------
    val LaserCyan: Color = Color(0xFF12B5AC)        // default laser / spotlight
    val LaserCyanInk: Color = Color(0xFF0B6E69)     // cyan text on white
    val LaserCyanGlow: Color = Color(0xFF37E0D6)   // glow only, not body text
    val LaserRed: Color = Color(0xFFD24B5E)         // warm red option / overtime
    val LaserRedInk: Color = Color(0xFFA83346)      // red text on white
    val LaserAmber: Color = Color(0xFFB97E1F)       // amber option
    val LaserAmberInk: Color = Color(0xFF8A5A12)   // amber text on white

    // ------------------------------------------------------------------
    // Status colours
    // ------------------------------------------------------------------
    val Success: Color = Color(0xFF3F7A5B)
    val OvertimeRed: Color = Color(0xFFD24B5E)

    // ------------------------------------------------------------------
    // White liquid-glass fills (alpha calibrated; never black veils)
    // ------------------------------------------------------------------
    val GlassWindow: Color = Color(0xE8FFFFFF)      // main window glass .91
    val GlassStrong: Color = Color(0xF5FFFFFF)      // dialog / W2 strong .96
    val GlassCard: Color = Color(0xCCFFFFFF)        // inner card / group .80
    val GlassPlate: Color = Color(0x99FFFFFF)       // light content plate .60
    val GlassPill: Color = Color(0xB3FFFFFF)        // capsule / chrome .70
    val GlassInput: Color = Color(0xD9FFFFFF)       // input field .85

    /** White veil for the blank-veil tool (S10, P1): bright translucent white. */
    val BlankVeilFill: Color = Color(0xD1FFFFFF)    // ~.82 white

    /** Spotlight outside-circle dim: neutral cool white glass at ~55% (not black). */
    val SpotOutsideGlass: Color = Color(0x8CF4F6FA)

    // ------------------------------------------------------------------
    // Hairlines / tracks: low-alpha brand ink, never black strokes
    // ------------------------------------------------------------------
    val Hairline: Color = Color(0x140B3F3B)         // rgba(11,63,59,.08)
    val HairlineStrong: Color = Color(0x260B3F3B)  // rgba(11,63,59,.15)
    val Track: Color = Color(0x1A0B3F3B)            // rgba(11,63,59,.10)

    // ------------------------------------------------------------------
    // Optical lighting brushes (real scene lighting is provided by Spatial SDK)
    // ------------------------------------------------------------------
    /** Face light: top-left soft box + cool teal bounce at bottom-right. */
    val FaceLight: Brush = Brush.linearGradient(
        0.00f to Color.White.copy(alpha = 0.95f),
        0.42f to Color.White.copy(alpha = 0.12f),
        0.56f to Color.Transparent,
        1.00f to Color(0x3337E0D6),
    )

    /** 1.5dp gradient rim light (138deg stop sequence). */
    val EdgeLight: Brush = Brush.linearGradient(
        0.00f to Color(0xFAFFFFFF),
        0.14f to Color(0xB8FFFFFF),
        0.38f to Color(0x2EFFFFFF),
        0.52f to Color(0x0DFFFFFF),
        0.74f to Color(0x4DFFFFFF),
        1.00f to Color(0xD1FFFFFF),
    )

    // ------------------------------------------------------------------
    // Cool-tinted shadows
    // ------------------------------------------------------------------
    val ShadowTint: Color = Color(0x330B3F3B)
    val ShadowTintSoft: Color = Color(0x1A0B3F3B)
    val ShadowPanelElevation: Dp = 10.dp
    val ShadowFloatElevation: Dp = 8.dp
    val ShadowChromeElevation: Dp = 6.dp
    val ShadowControlElevation: Dp = 4.dp

    // ------------------------------------------------------------------
    // Type scale (spatial reading order; body >= 17 Medium)
    // ------------------------------------------------------------------
    val HeroSize = 40.sp
    val DisplaySize = 34.sp
    val TitleSize = 24.sp
    val SectionSize = 20.sp
    val CardTitleSize = 19.sp
    val BodySize = 17.sp
    val BodySmSize = 15.sp
    val MetaSize = 14.sp
    val CaptionSize = 12.sp

    val WeightMedium: FontWeight = FontWeight.Medium
    val WeightSemibold: FontWeight = FontWeight.SemiBold
    val WeightBold: FontWeight = FontWeight.Bold

    // ------------------------------------------------------------------
    // Motion
    // ------------------------------------------------------------------
    const val FADE_MS: Int = 180

    /** Unified no-bouncy content spring for page / panel transitions. */
    fun <T> contentSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}

/** Force a 60x60dp minimum gaze / pinch / controller / keyboard hit target. */
fun Modifier.slideHitTarget(): Modifier =
    this.sizeIn(minWidth = SlideTokens.HitMin, minHeight = SlideTokens.HitMin)

/**
 * SlideSpace unified pure-white liquid-glass surface:
 * cool shadow -> clip -> translucent white fill -> [SlideTokens.FaceLight]
 * lighting -> 1.5dp [SlideTokens.EdgeLight] gradient rim. No black strokes.
 *
 * @param shape concentric rounded shape (default panel radius)
 * @param fill glass fill colour (window / card / pill tokens)
 * @param opaque high-contrast degradation: solid fill + light hairline rim
 * @param rim gradient rim brush
 * @param faceLight surface lighting brush
 * @param elevation cool shadow elevation
 */
fun Modifier.slideGlassSurface(
    shape: Shape = RoundedCornerShape(SlideTokens.RadiusPanel),
    fill: Color = SlideTokens.GlassCard,
    opaque: Boolean = false,
    rim: Brush = SlideTokens.EdgeLight,
    faceLight: Brush = SlideTokens.FaceLight,
    elevation: Dp = SlideTokens.ShadowPanelElevation,
): Modifier {
    if (opaque) {
        return this
            .clip(shape)
            .background(fill.copy(alpha = 1f))
            .border(width = 1.dp, color = SlideTokens.HairlineStrong, shape = shape)
    }
    return this
        .shadow(elevation, shape, clip = false,
            ambientColor = SlideTokens.ShadowTint, spotColor = SlideTokens.ShadowTint)
        .clip(shape)
        .background(fill)
        .background(faceLight)
        .border(width = SlideTokens.RimWidth, brush = rim, shape = shape)
}
