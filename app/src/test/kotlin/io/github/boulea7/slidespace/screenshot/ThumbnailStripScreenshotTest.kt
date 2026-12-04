package io.github.boulea7.slidespace.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.presenter.ThumbnailStrip

/**
 * WP8 thumbnail strip gate at a wide 1600x150dp frame (3200x300 px) so all 11
 * 120x68dp tiles fit without scrolling; tile 6 (0-based 5, the NOTES_TIMER
 * page) carries the 2dp BrandInk rim and bold page number.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PresenterScreenFixtures.STRIP_QUALIFIERS, application = Application::class)
class ThumbnailStripScreenshotTest {

    @Test
    fun realThumbnailStripChineseWithCurrentRim() {
        ScreenshotCapture.capture(
            fileName = "real-thumb-strip-zh.png",
            expectedWidthPx = PresenterScreenFixtures.STRIP_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.STRIP_HEIGHT_PX,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(SlideTokens.Paper1, SlideTokens.Paper0))),
                contentAlignment = Alignment.Center,
            ) {
                ThumbnailStrip(
                    state = PresenterScreenFixtures.presenterZh(),
                    copy = ZhCopy,
                    imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
                    onJump = {},
                )
            }
        }
    }
}
