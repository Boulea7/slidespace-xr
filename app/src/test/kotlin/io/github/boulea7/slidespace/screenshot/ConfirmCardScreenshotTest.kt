package io.github.boulea7.slidespace.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import io.github.boulea7.slidespace.app.ConfirmRequest
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.components.ConfirmCard

/**
 * WP8 destructive confirmation leaf frame (560x460dp xhdpi = 1120x920 px):
 * soft-red warning tile, the irreversible-scope copy, Cancel glass button and
 * the solid warm-red Confirm button with the >=24dp isolation gap.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PresenterScreenFixtures.CONFIRM_QUALIFIERS, application = Application::class)
class ConfirmCardScreenshotTest {

    @Test
    fun realConfirmCardClearAllChinese() {
        ScreenshotCapture.capture(
            fileName = "real-confirm-card-zh.png",
            expectedWidthPx = PresenterScreenFixtures.CONFIRM_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.CONFIRM_HEIGHT_PX,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(SlideTokens.Paper1, SlideTokens.Paper0)))
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                ConfirmCard(
                    confirm = ConfirmRequest.ClearAllData,
                    copy = ZhCopy,
                    onConfirm = {},
                    onCancel = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    /**
     * S13 DeleteDeck leaf frame (same 560x460dp xhdpi canvas = 1120x920 px):
     * the card names the resolved review PDF twice in the bilingual confirm
     * template and keeps the same warning tile + Cancel / warm-red Confirm row.
     */
    @Test
    fun realConfirmDeleteDeckChinese() {
        ScreenshotCapture.capture(
            fileName = "real-confirm-delete-deck-zh.png",
            expectedWidthPx = PresenterScreenFixtures.CONFIRM_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.CONFIRM_HEIGHT_PX,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(SlideTokens.Paper1, SlideTokens.Paper0)))
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                ConfirmCard(
                    confirm = ConfirmRequest.DeleteDeck("lib-pdf-review-v3-2f9c4a7e1b6d"),
                    copy = ZhCopy,
                    onConfirm = {},
                    onCancel = {},
                    deckName = "空间课件评审稿-v3.pdf",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
