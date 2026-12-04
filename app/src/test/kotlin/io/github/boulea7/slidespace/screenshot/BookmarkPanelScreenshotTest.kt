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
import io.github.boulea7.slidespace.i18n.EnCopy
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.presenter.BookmarkPanel

/**
 * S11 bookmark panel leaf gates at `w420dp-h560dp-xhdpi` (840×1120 px):
 * the real [BookmarkPanel] strong-glass card at its contracted 380dp width /
 * 480dp max height, rendered in zh with the three sorted fixture bookmarks
 * (0-based {1,4,7} -> rows "书签 · 第 2/5/8 页") and in en with {2,4}
 * ("Bookmark · page 3/5"). Every frame passes the shared capture gates
 * (exact dimensions, non-blank variance, near-black fraction < 1%) and is
 * opened for visual inspection: complete rows, no truncation, no placeholder.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = BookmarkPanelScreenshotTest.QUALIFIERS, application = Application::class)
class BookmarkPanelScreenshotTest {

    @Test
    fun realLeafBookmarkPanelChinese() {
        ScreenshotCapture.capture(
            fileName = "real-leaf-bookmark-panel-zh.png",
            expectedWidthPx = WIDTH_PX,
            expectedHeightPx = HEIGHT_PX,
        ) {
            PanelStage {
                BookmarkPanel(
                    bookmarks = ZH_BOOKMARKS,
                    pageCount = PresenterScreenFixtures.PAGE_COUNT,
                    copy = ZhCopy,
                    onJump = {},
                    onRemove = {},
                    onClose = {},
                )
            }
        }
    }

    @Test
    fun realLeafBookmarkPanelEnglish() {
        ScreenshotCapture.capture(
            fileName = "real-leaf-bookmark-panel-en.png",
            expectedWidthPx = WIDTH_PX,
            expectedHeightPx = HEIGHT_PX,
        ) {
            PanelStage {
                BookmarkPanel(
                    bookmarks = EN_BOOKMARKS,
                    pageCount = PresenterScreenFixtures.PAGE_COUNT,
                    copy = EnCopy,
                    onJump = {},
                    onRemove = {},
                    onClose = {},
                )
            }
        }
    }

    /** Cool paper stage centering the 380dp card inside the 420dp frame. */
    @Composable
    private fun PanelStage(content: @Composable () -> Unit) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(SlideTokens.Paper1, SlideTokens.Paper0))),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }

    private companion object {
        const val QUALIFIERS: String = "w420dp-h560dp-xhdpi"
        const val WIDTH_PX: Int = 420 * 2
        const val HEIGHT_PX: Int = 560 * 2
        val ZH_BOOKMARKS: Set<Int> = setOf(1, 4, 7)
        val EN_BOOKMARKS: Set<Int> = setOf(2, 4)
    }
}
