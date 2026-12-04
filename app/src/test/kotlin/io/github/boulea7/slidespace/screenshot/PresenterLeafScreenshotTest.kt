package io.github.boulea7.slidespace.screenshot

import android.app.Application
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import io.github.boulea7.slidespace.i18n.EnCopy
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.ui.presenter.PresenterScreenContent

/**
 * WP8 visual gate for the real W2 Presenter inner tree at the frozen
 * 1000x760dp xhdpi frame (2000x1520 px): title bar `Presenter · {name}` +
 * close, left current-page pane + 360dp next thumb + next button, right timer
 * card + four-line notes editor, bottom 11-tile thumbnail strip with the
 * current (page 6, NOTES_TIMER) 2dp BrandInk rim. Both locales are captured and
 * every PNG is visually inspected by the implementing agent.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PresenterScreenFixtures.PRESENTER_QUALIFIERS, application = Application::class)
class PresenterLeafScreenshotTest {

    @Test
    fun realPresenterChinese() {
        ScreenshotCapture.capture(
            fileName = "real-presenter-zh.png",
            expectedWidthPx = PresenterScreenFixtures.PRESENTER_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.PRESENTER_HEIGHT_PX,
        ) {
            PresenterScreenContent(
                state = PresenterScreenFixtures.presenterZh(),
                copy = ZhCopy,
                onDispatch = {},
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
            )
        }
    }

    @Test
    fun realPresenterEnglish() {
        ScreenshotCapture.capture(
            fileName = "real-presenter-en.png",
            expectedWidthPx = PresenterScreenFixtures.PRESENTER_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.PRESENTER_HEIGHT_PX,
        ) {
            PresenterScreenContent(
                state = PresenterScreenFixtures.presenterEn(),
                copy = EnCopy,
                onDispatch = {},
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
            )
        }
    }
}
