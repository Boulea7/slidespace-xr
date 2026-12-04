package io.github.boulea7.slidespace.screenshot

import android.app.Application
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import io.github.boulea7.slidespace.app.SlideSettings
import io.github.boulea7.slidespace.app.ports.NoopHapticPort
import io.github.boulea7.slidespace.i18n.AppLanguage
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.ui.audience.AudienceScreenContent

/**
 * S10 blank-veil judge frames (SPEC §2 S10 acceptance): renders the REAL
 * [AudienceScreenContent] tree with the locked 11-page sample art behind the
 * veil, at the frozen audience window size (w1280dp-h720dp-xhdpi ->
 * 2560x1440).
 *
 * - [audienceVeilOnAcknowledgedChinese]: `blankVeil = true` with the first-use
 *   risk row acknowledged, so only the lower-middle non-interactive glass hint
 *   pill (`copy.blankVeilOnHint`) is visible; the control-bar veil button is
 *   in its selected solid BrandInk tile. The whole frame stays bright (white
 *   veil, near-black fraction under the capture gate) and the underlying page
 *   text is washed to illegibility.
 * - [audienceVeilRiskCardChinese]: first run with `veilRiskAcknowledged =
 *   false`, so the centered GlassStrong risk card (Warning icon,
 *   `copy.veilRisk`, and the `copy.veilRiskAck` button) is mounted.
 *
 * Both frames pass the shared [ScreenshotCapture] pixel gates (exact size,
 * non-blank variance, near-black fraction < 1%); the white veil is never a
 * black mask. Outputs land in `store.screens.dir` (the `recordStoreScreens`
 * task records them under `store/screens`).
 */
@RunWith(RobolectricTestRunner::class)
class BlankVeilScreenshotTest {

    @Test
    @Config(qualifiers = StoreScreenFixtures.AUDIENCE_QUALIFIERS, application = Application::class)
    fun audienceVeilOnAcknowledgedChinese() {
        ScreenshotCapture.capture(
            fileName = "real-window-audience-veil-zh.png",
            expectedWidthPx = StoreScreenFixtures.AUDIENCE_WIDTH_PX,
            expectedHeightPx = StoreScreenFixtures.AUDIENCE_HEIGHT_PX,
        ) {
            AudienceScreenContent(
                state = veilOnAcknowledgedZh(),
                copy = ZhCopy,
                onDispatch = {},
                picker = null,
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
                haptics = NoopHapticPort,
            )
        }
    }

    @Test
    @Config(qualifiers = StoreScreenFixtures.AUDIENCE_QUALIFIERS, application = Application::class)
    fun audienceVeilRiskCardChinese() {
        ScreenshotCapture.capture(
            fileName = "real-audience-veil-risk-zh.png",
            expectedWidthPx = StoreScreenFixtures.AUDIENCE_WIDTH_PX,
            expectedHeightPx = StoreScreenFixtures.AUDIENCE_HEIGHT_PX,
        ) {
            AudienceScreenContent(
                state = veilRiskUnacknowledgedZh(),
                copy = ZhCopy,
                onDispatch = {},
                picker = null,
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
                haptics = NoopHapticPort,
            )
        }
    }
}

/** S10 veil on after acknowledgement: current page 4 (WINDOW_TOPOLOGY) washed by the white veil. */
private fun veilOnAcknowledgedZh() =
    StoreScreenFixtures.deckZh().copy(
        blankVeil = true,
        settings = SlideSettings(
            language = AppLanguage.ZH,
            timerTargetSeconds = 60,
            veilRiskAcknowledged = true,
        ),
    )

/** S10 first run: the centered bright risk card blocks the veil-on hint pill. */
private fun veilRiskUnacknowledgedZh() =
    StoreScreenFixtures.deckZh().copy(
        blankVeil = true,
        settings = SlideSettings(
            language = AppLanguage.ZH,
            timerTargetSeconds = 60,
            veilRiskAcknowledged = false,
        ),
    )
