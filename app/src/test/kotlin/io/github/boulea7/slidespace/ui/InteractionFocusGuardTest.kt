package io.github.boulea7.slidespace.ui

import io.github.boulea7.slidespace.support.SourceFiles
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * WP7 interaction / visual structure guard (source-level; runtime hit dispatch
 * lives in Compose/PICO and is exercised by the Roborazzi frames). Locks the
 * ≥60dp hit-target contract, the no-near-black visual red line, the keyboard
 * bridge wiring and the P0 cut (no B/K/C routing, no bookmark/blank-veil/
 * subtitle P1 entries in the UI).
 */
class InteractionFocusGuardTest {

    private val uiDir: File =
        SourceFiles.mainFile("kotlin/io/github/boulea7/slidespace/ui")

    private fun readUi(relative: String): String =
        File(uiDir, relative).readText(Charsets.UTF_8)

    private fun allUiSources(): List<File> =
        uiDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    @Test
    fun kitButtonsEnforceHitMin60AndIconButtonIs64Visual() {
        val kit = readUi("components/UiKit.kt")
        assertTrue("UiKit must reference SlideTokens.HitMin (60dp contract)", kit.contains("SlideTokens.HitMin"))

        val primary = kit.sliceBetween("fun SlidePrimaryButton(", "fun SlideGlassButton(")
        assertTrue("SlidePrimaryButton must enforce 60dp min height", primary.contains("heightIn(min = SlideTokens.HitMin)"))
        assertTrue("SlidePrimaryButton must use BrandInk solid fill", primary.contains("SlideTokens.BrandInk"))
        assertTrue("SlidePrimaryButton pressed state must use BrandInkStrong", primary.contains("SlideTokens.BrandInkStrong"))
        assertTrue("SlidePrimaryButton text must be white on brand", primary.contains("SlideTokens.InkOnBrand"))

        val glass = kit.sliceBetween("fun SlideGlassButton(", "/**\n * Icon-only button")
        assertTrue("SlideGlassButton must enforce 60dp min height", glass.contains("heightIn(min = SlideTokens.HitMin)"))
        assertTrue("SlideGlassButton must use white glass surface", glass.contains("slideGlassSurface("))

        val icon = kit.sliceBetween("fun SlideIconButton(", "/**\n * White liquid-glass card")
        assertTrue("UiKit must declare the 64dp icon visual tile",
            kit.contains("private val IconButtonVisual: Dp = 64.dp"))
        assertTrue("SlideIconButton must use the 64dp visual tile", icon.contains("IconButtonVisual"))
        assertTrue("SlideIconButton must apply slideHitTarget() (60dp target)", icon.contains(".slideHitTarget()"))

        val chip = kit.sliceBetween("fun SlideChip(", "/**\n * Generic equal-width segmented")
        assertTrue("SlideChip must enforce 60dp min height", chip.contains("heightIn(min = SlideTokens.HitMin)"))

        val sliderRow = kit.sliceBetween("fun SlideSliderRow(", "/**\n * Custom brand slider")
        assertTrue("SlideSliderRow must enforce 60dp row height", sliderRow.contains("heightIn(min = SlideTokens.HitMin)"))
        assertTrue("SlideSliderRow must host the SlideSlider", sliderRow.contains("SlideSlider("))
        // Arrow-key stepping lives on the SlideSlider node via the shared helper.
        assertTrue("UiKit SlideSlider must apply the arrow-key handler", kit.contains(".onSliderKeyEvent("))
        val gestures = readUi("components/SliderGestures.kt")
        assertTrue("SliderGestures must define the DPAD key handler", gestures.contains("fun Modifier.onSliderKeyEvent("))
        assertTrue("SliderGestures must map DPAD left/right to steps", gestures.contains("KEYCODE_DPAD_RIGHT"))

        val switchRow = kit.sliceBetween("fun SlideSwitchRow(", "/**\n * Custom brand switch")
        assertTrue("SlideSwitchRow must enforce 60dp row height", switchRow.contains("heightIn(min = SlideTokens.HitMin)"))

        val tokens = SourceFiles.mainFile("kotlin/io/github/boulea7/slidespace/tokens/SlideTokens.kt").readText(Charsets.UTF_8)
        assertTrue("SlideTokens.HitMin must be 60.dp", tokens.contains("val HitMin: Dp = 60.dp"))
        assertTrue("Minimum gap must be 16.dp", tokens.contains("val GapMin: Dp = 16.dp"))
    }

    @Test
    fun noUiChromeUsesBlackColorOrBlackBorders() {
        val blackBorderRegex = Regex(
            """border\s*\([^)]*(Color\.Black|0xFF000000|0xff000000|#000000|#000)\b""",
            RegexOption.DOT_MATCHES_ALL,
        )
        allUiSources().forEach { file ->
            val text = file.readText(Charsets.UTF_8)
            assertFalse(
                "${file.name} must not draw a black/solid-#000 border (use gradient rim / hairline)",
                blackBorderRegex.containsMatchIn(text),
            )
            assertFalse(
                "${file.name} must not reference Color.Black in UI chrome",
                text.contains("Color.Black"),
            )
        }
    }

    @Test
    fun audienceRootRoutesKeysThroughFrozenRouterAndEscToBackChain() {
        val bridge = readUi("input/SlideKeyBridge.kt")
        assertTrue("key bridge must attach onPreviewKeyEvent", bridge.contains("onPreviewKeyEvent"))
        assertTrue("key bridge must call SlideKeyRouter.route", bridge.contains("SlideKeyRouter.route("))
        assertTrue("Esc route must invoke the back callback", bridge.contains("KeyRoute.BACK ->"))
        assertTrue("L begin must set laser move hold + LASER tool", bridge.contains("KeyRoute.LASER_MOVE_BEGIN"))
        assertTrue("L end must clear laser move hold", bridge.contains("KeyRoute.LASER_MOVE_END"))
        assertTrue("direction routes must move the pointer", bridge.contains("SlideKeyRouter.movePoint("))

        val audience = readUi("audience/AudienceScreen.kt")
        assertTrue("Audience root must install slideKeyPreview", audience.contains(".slideKeyPreview("))
        assertTrue("Audience must collect the back callback", audience.contains("onBack"))
    }

    @Test
    fun p0SourceHasNoBKCKeyRoutingAndNoP1UiEntries() {
        // The frozen router intentionally leaves the P1 letter keys unconsumed.
        val router = SourceFiles.mainFile("kotlin/io/github/boulea7/slidespace/app/input/SlideKeyRouter.kt")
            .readText(Charsets.UTF_8)
        assertTrue(
            "B/K/C (white veil / bookmark / subtitle P1 keys) must route to NONE",
            router.contains("KEYCODE_B, KEYCODE_K, KEYCODE_C -> KeyRoute.NONE"),
        )

        // No UI surface may dispatch the P1-only intents (their controller seams
        // remain for later packages but P0 hides every entry).
        val p1Intents = listOf("SlideIntent.ToggleBookmark", "SlideIntent.ToggleBlankVeil", "SlideIntent.ToggleSubtitle")
        allUiSources().forEach { file ->
            val text = file.readText(Charsets.UTF_8)
            p1Intents.forEach { intent ->
                assertFalse("${file.name} must not wire the P1 intent $intent", text.contains(intent))
            }
        }

        // The audience capsule must not render the P1 chrome buttons.
        val controls = readUi("audience/AudienceControls.kt")
        assertFalse("AudienceControls must not reference a bookmark entry", controls.contains("Bookmark"))
        assertFalse("AudienceControls must not reference a blank-veil entry", controls.contains("BlankVeil"))
        assertFalse("AudienceControls must not reference a subtitle entry", controls.contains("Subtitle"))
    }

    @Test
    fun windowGraphWiresRealAudienceAndPresenterLauncher() {
        val root = readUi("SlideRoot.kt")
        assertTrue("SlideRoot must host AudienceScreenContent", root.contains("AudienceScreenContent("))
        assertTrue("SlideRoot must keep the DefaultWindowContainer", root.contains("DefaultWindowContainer {"))
        assertTrue("SlideRoot must declare the presenter WindowContainer id", root.contains("PRESENTER_WINDOW_ID"))
        assertTrue("SlideRoot must open the presenter via WindowLauncher", root.contains("WindowLauncher.openPresenterWindow("))
        assertTrue("SlideRoot must close the presenter via WindowLauncher", root.contains("WindowLauncher.closePresenterWindow("))
        assertTrue("SlideRoot must sync the bilingual holder from state.language", root.contains("i18n?.setLanguage(state.language)"))
        assertTrue("SlideRoot must apply the text-density scale", root.contains("SlideTextDensity(state.settings.textScale)"))
        assertTrue("SlideRoot must apply the zero-hover-buzz haptic config", root.contains("ZeroHoverBuzzHapticConfiguration"))

        val launcher = readUi("WindowLauncher.kt")
        assertTrue("WindowLauncher must call openWindowContainer with PRESENTER_WINDOW_ID",
            launcher.contains("openWindowContainer(PRESENTER_WINDOW_ID, PRESENTER_WINDOW_ID"))
        assertTrue("WindowLauncher SDK calls must be runCatching-wrapped", launcher.contains("runCatching"))
    }
}

/** Returns the source region from [startMarker] up to (but excluding) [endMarker]. */
private fun String.sliceBetween(startMarker: String, endMarker: String): String {
    val start = indexOf(startMarker)
    if (start < 0) return ""
    val end = indexOf(endMarker, start + startMarker.length)
    return if (end < 0) substring(start) else substring(start, end)
}
