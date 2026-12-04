package io.github.boulea7.slidespace.screenshot

import android.app.Application
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import io.github.boulea7.slidespace.app.PointerTool
import io.github.boulea7.slidespace.app.SlideSettings
import io.github.boulea7.slidespace.app.SlideState
import io.github.boulea7.slidespace.app.ports.NoopHapticPort
import io.github.boulea7.slidespace.domain.NormalizedPoint
import io.github.boulea7.slidespace.i18n.AppLanguage
import io.github.boulea7.slidespace.i18n.EnCopy
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.ui.audience.AudienceScreenContent
import io.github.boulea7.slidespace.ui.input.SlideKeyContext
import io.github.boulea7.slidespace.ui.presenter.PresenterScreenContent

/**
 * WP9 full inner-window summary frames (SPEC §11.2 `WindowInnerScreenshotTest`):
 * renders the REAL plain Compose inner trees of both windows — never the PICO
 * Spatial containers — at the frozen window dp x xhdpi sizes, each in zh and
 * en, injected with deterministic [SlideState] fixtures and the synthetic
 * bitmap [StoreScreenFixtures.FixturePageImageProvider].
 *
 * The Audience frames exercise the WP9 overlays inside the real [SlideCanvas]:
 * - zh: LASER tool with the brand-cyan dot at (0.68, 0.42) and the L-hold
 *   context active so the core renders at full brightness;
 * - en: SPOTLIGHT tool at the centre with rho = 0.18, showing the EvenOdd
 *   neutral-white glass dim over the synthetic page.
 *
 * The Presenter frames reuse the WP8 11-page zh/en fixtures (the current page
 * is the NOTES_TIMER sample art; notes, timer, thumbnail strip) with the
 * no-op haptic port for deterministic frames.
 *
 * Outputs: `real-window-audience-zh.png` / `-en.png` (2560x1440) and
 * `real-window-presenter-zh.png` / `-en.png` (2000x1520), plus the S11
 * `real-window-presenter-bookmarks-zh.png` (2000x1520, bookmark panel open),
 * under `store.screens.dir`. Every frame passes the shared capture gates and
 * is opened for visual inspection.
 */
@RunWith(RobolectricTestRunner::class)
class WindowInnerScreenshotTest {

    @Test
    @Config(qualifiers = StoreScreenFixtures.AUDIENCE_QUALIFIERS, application = Application::class)
    fun audienceWindowChineseWithLaser() {
        ScreenshotCapture.capture(
            fileName = "real-window-audience-zh.png",
            expectedWidthPx = StoreScreenFixtures.AUDIENCE_WIDTH_PX,
            expectedHeightPx = StoreScreenFixtures.AUDIENCE_HEIGHT_PX,
        ) {
            AudienceScreenContent(
                state = audienceLaserZh(),
                copy = ZhCopy,
                onDispatch = {},
                picker = null,
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
                keyContext = SlideKeyContext().apply { laserMoveHeld = true },
                haptics = NoopHapticPort,
            )
        }
    }

    @Test
    @Config(qualifiers = StoreScreenFixtures.AUDIENCE_QUALIFIERS, application = Application::class)
    fun audienceWindowEnglishWithSpotlight() {
        ScreenshotCapture.capture(
            fileName = "real-window-audience-en.png",
            expectedWidthPx = StoreScreenFixtures.AUDIENCE_WIDTH_PX,
            expectedHeightPx = StoreScreenFixtures.AUDIENCE_HEIGHT_PX,
        ) {
            AudienceScreenContent(
                state = audienceSpotlightEn(),
                copy = EnCopy,
                onDispatch = {},
                picker = null,
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
                haptics = NoopHapticPort,
            )
        }
    }

    @Test
    @Config(qualifiers = PresenterScreenFixtures.PRESENTER_QUALIFIERS, application = Application::class)
    fun presenterWindowChinese() {
        ScreenshotCapture.capture(
            fileName = "real-window-presenter-zh.png",
            expectedWidthPx = PresenterScreenFixtures.PRESENTER_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.PRESENTER_HEIGHT_PX,
        ) {
            PresenterScreenContent(
                state = PresenterScreenFixtures.presenterZh(),
                copy = ZhCopy,
                onDispatch = {},
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
                haptics = NoopHapticPort,
            )
        }
    }

    @Test
    @Config(qualifiers = PresenterScreenFixtures.PRESENTER_QUALIFIERS, application = Application::class)
    fun presenterWindowEnglish() {
        ScreenshotCapture.capture(
            fileName = "real-window-presenter-en.png",
            expectedWidthPx = PresenterScreenFixtures.PRESENTER_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.PRESENTER_HEIGHT_PX,
        ) {
            PresenterScreenContent(
                state = PresenterScreenFixtures.presenterEn(),
                copy = EnCopy,
                onDispatch = {},
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
                haptics = NoopHapticPort,
            )
        }
    }

    @Test
    @Config(qualifiers = PresenterScreenFixtures.PRESENTER_QUALIFIERS, application = Application::class)
    fun presenterBookmarkPanelChinese() {
        // S11: the W2 window with the bookmark list overlay open from the
        // title-bar panel button (initialBookmarkPanelOpen seam). The zh
        // fixture carries bookmarks {1,4,7}: three complete rows
        // (pages 2/5/8) inside the 380dp GlassStrong card at TopEnd.
        ScreenshotCapture.capture(
            fileName = "real-window-presenter-bookmarks-zh.png",
            expectedWidthPx = PresenterScreenFixtures.PRESENTER_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.PRESENTER_HEIGHT_PX,
        ) {
            PresenterScreenContent(
                state = PresenterScreenFixtures.presenterZh(),
                copy = ZhCopy,
                onDispatch = {},
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
                haptics = NoopHapticPort,
                initialBookmarkPanelOpen = true,
            )
        }
    }
}

/** W1 zh DECK frame with the cyan laser locked at a right-of-centre point. */
private fun audienceLaserZh(): SlideState =
    StoreScreenFixtures.deckZh().copy(
        language = AppLanguage.ZH,
        settings = SlideSettings(
            language = AppLanguage.ZH,
            laserColorArgb = SlideSettings.DEFAULT_LASER_COLOR_ARGB,
            reduceMotion = false,
            hapticsEnabled = true,
        ),
        pointerTool = PointerTool.LASER,
        laserPoint = NormalizedPoint(0.68, 0.42),
    )

/** W1 en DECK frame with the spotlight at rho=0.18 centred. */
private fun audienceSpotlightEn(): SlideState =
    StoreScreenFixtures.deckZh().copy(
        language = AppLanguage.EN,
        settings = SlideSettings(
            language = AppLanguage.EN,
            spotRadiusFraction = 0.18,
            hapticsEnabled = true,
        ),
        pointerTool = PointerTool.SPOTLIGHT,
        laserPoint = NormalizedPoint.CENTER,
    )
