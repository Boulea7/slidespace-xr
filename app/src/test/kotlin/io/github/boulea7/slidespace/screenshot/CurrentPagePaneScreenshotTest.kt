package io.github.boulea7.slidespace.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.presenter.CurrentPagePane

/**
 * Isolated WP8 CurrentPagePane leaf frame (640x360dp xhdpi = 1280x720 px):
 * the glass panel with the current 16:9 page bitmap and the page caption.
 * Also serves as the layout diagnostic for the presenter assembly.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w640dp-h360dp-xhdpi", application = Application::class)
class CurrentPagePaneScreenshotTest {

    @Test
    fun realCurrentPagePaneChinese() {
        ScreenshotCapture.capture(
            fileName = "real-current-page-pane-zh.png",
            expectedWidthPx = 1280,
            expectedHeightPx = 720,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(SlideTokens.Paper1, SlideTokens.Paper0)))
                    .padding(16.dp),
            ) {
                CurrentPagePane(
                    state = PresenterScreenFixtures.presenterZh(),
                    copy = ZhCopy,
                    imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
