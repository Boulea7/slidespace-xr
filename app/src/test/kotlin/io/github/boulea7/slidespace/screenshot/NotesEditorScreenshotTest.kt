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
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.presenter.NotesEditor

/**
 * WP8 NotesEditor three-state visual gate (460x420dp xhdpi = 920x840 px):
 * empty placeholder, multi-line draft, and the `Saved · HH:mm` stamp state.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PresenterScreenFixtures.NOTES_QUALIFIERS, application = Application::class)
class NotesEditorScreenshotTest {

    @Test
    fun realNotesEmptyChinese() {
        ScreenshotCapture.capture(
            fileName = "real-notes-empty-zh.png",
            expectedWidthPx = PresenterScreenFixtures.NOTES_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.NOTES_HEIGHT_PX,
        ) {
            NotesHost {
                NotesEditor(
                    notesDraft = "",
                    copy = ZhCopy,
                    savedAtMs = null,
                    onNotesChanged = {},
                    onSaveNow = {},
                    onFocusChanged = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    @Test
    fun realNotesDraftChinese() {
        ScreenshotCapture.capture(
            fileName = "real-notes-draft-zh.png",
            expectedWidthPx = PresenterScreenFixtures.NOTES_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.NOTES_HEIGHT_PX,
        ) {
            NotesHost {
                NotesEditor(
                    notesDraft = PresenterScreenFixtures.NOTES_ZH,
                    copy = ZhCopy,
                    savedAtMs = null,
                    onNotesChanged = {},
                    onSaveNow = {},
                    onFocusChanged = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    @Test
    fun realNotesSavedChinese() {
        ScreenshotCapture.capture(
            fileName = "real-notes-saved-zh.png",
            expectedWidthPx = PresenterScreenFixtures.NOTES_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.NOTES_HEIGHT_PX,
        ) {
            NotesHost {
                NotesEditor(
                    notesDraft = PresenterScreenFixtures.NOTES_ZH,
                    copy = ZhCopy,
                    savedAtMs = PresenterScreenFixtures.SAVED_AT_MS,
                    onNotesChanged = {},
                    onSaveNow = {},
                    onFocusChanged = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    @Composable
    private fun NotesHost(content: @Composable () -> Unit) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(SlideTokens.Paper1, SlideTokens.Paper0)))
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}
