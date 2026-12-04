package io.github.boulea7.slidespace.screenshot

import android.app.Application
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import io.github.boulea7.slidespace.i18n.EnCopy
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.ui.audience.AudienceScreenContent

/**
 * S13 visual gate: the REAL plain inner W1 Audience tree with the non-empty
 * recent-deck library fixture at the frozen 1280x720dp xhdpi frame
 * (2560x1440 px).
 *
 * Frames:
 *  - real-audience-home-library-zh / -en: widened 1080dp home column with the
 *    "pick a recent deck" title, PDF CTA, original sample card and the three
 *    RecentDeckShelf rows (sample 11p / 6 minutes, review PDF 24p / 3 hours,
 *    roadshow PDF 18p / 2 days) with BrandSoft kind tiles, meta lines and
 *    trailing trash buttons;
 *  - real-audience-delete-deck-confirm-zh: the global Audience confirm host
 *    over the library: cool 10% BrandInk scrim + the DeleteDeck ConfirmCard
 *    naming the review PDF twice with Cancel / warm-red Confirm.
 *
 * Every PNG is opened and visually inspected by the implementing agent (all
 * three rows complete, no clipping / half-cut labels / overlap / near-black
 * fills; English meta does not overflow). [ScreenshotCapture] asserts exact
 * dimensions, byte size, luminance variance and the near-black fraction gate.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = StoreScreenFixtures.AUDIENCE_QUALIFIERS, application = Application::class)
class HomeLibraryScreenshotTest {

    @Test
    fun realAudienceHomeLibraryChinese() {
        ScreenshotCapture.capture(
            fileName = "real-audience-home-library-zh.png",
            expectedWidthPx = StoreScreenFixtures.AUDIENCE_WIDTH_PX,
            expectedHeightPx = StoreScreenFixtures.AUDIENCE_HEIGHT_PX,
        ) {
            AudienceScreenContent(
                state = StoreScreenFixtures.homeWithLibraryZh(),
                copy = ZhCopy,
                onDispatch = {},
                picker = null,
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
            )
        }
    }

    @Test
    fun realAudienceHomeLibraryEnglish() {
        ScreenshotCapture.capture(
            fileName = "real-audience-home-library-en.png",
            expectedWidthPx = StoreScreenFixtures.AUDIENCE_WIDTH_PX,
            expectedHeightPx = StoreScreenFixtures.AUDIENCE_HEIGHT_PX,
        ) {
            AudienceScreenContent(
                state = StoreScreenFixtures.homeWithLibraryEn(),
                copy = EnCopy,
                onDispatch = {},
                picker = null,
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
            )
        }
    }

    @Test
    fun realAudienceDeleteDeckConfirmChinese() {
        ScreenshotCapture.capture(
            fileName = "real-audience-delete-deck-confirm-zh.png",
            expectedWidthPx = StoreScreenFixtures.AUDIENCE_WIDTH_PX,
            expectedHeightPx = StoreScreenFixtures.AUDIENCE_HEIGHT_PX,
        ) {
            AudienceScreenContent(
                state = StoreScreenFixtures.deleteDeckConfirmZh(),
                copy = ZhCopy,
                onDispatch = {},
                picker = null,
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
            )
        }
    }
}
