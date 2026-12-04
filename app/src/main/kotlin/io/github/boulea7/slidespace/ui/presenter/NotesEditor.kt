package io.github.boulea7.slidespace.ui.presenter

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.components.SlideTimeFormat
import io.github.boulea7.slidespace.tokens.slideGlassSurface

/**
 * W2 speaker notes editor (WP8 / S06). The value is the single
 * [io.github.boulea7.slidespace.app.SlideState.notesDraft]; every keystroke
 * dispatches NotesChanged and the controller/NotesStore coalesce persistence at
 * 500 ms. Losing focus or Ctrl/Cmd+S dispatches SaveNotesNow (force flush) and
 * the state stamps [savedAtMs], shown as `Saved · HH:mm`. A short local
 * "Saving…" indicator mirrors the debounced write window.
 *
 * The field is at least four lines tall with Body 17 text on a glass input; the
 * root focus callback lets the window key router yield all keys to the editor
 * except Esc.
 */
@Composable
fun NotesEditor(
    notesDraft: String,
    copy: SlideCopy,
    savedAtMs: Long?,
    onNotesChanged: (String) -> Unit,
    onSaveNow: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var saving by remember { mutableStateOf(false) }

    // Mirror the 500 ms store debounce with a lightweight saving indicator.
    LaunchedEffect(notesDraft) {
        if (notesDraft.isNotEmpty() && savedAtMs == null) {
            saving = true
            kotlinx.coroutines.delay(SAVING_INDICATOR_MS)
            saving = false
        } else {
            saving = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusPanel),
                fill = SlideTokens.GlassWindow,
                elevation = SlideTokens.ShadowChromeElevation,
            )
            .padding(SlideTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space8),
    ) {
        Text(
            text = copy.notesEditorA11y,
            fontSize = SlideTokens.BodySmSize,
            fontWeight = SlideTokens.WeightSemibold,
            color = SlideTokens.BrandInkStrong,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = NOTES_MIN_HEIGHT_DP.dp)
                .clip(RoundedCornerShape(SlideTokens.RadiusRow))
                .background(SlideTokens.GlassInput)
                .onFocusChanged { state -> onFocusChanged(state.isFocused) }
                .onPreviewKeyEvent { event ->
                    val native = event.nativeKeyEvent
                    if (native.action == AndroidKeyEvent.ACTION_DOWN &&
                        native.keyCode == AndroidKeyEvent.KEYCODE_S &&
                        (native.isCtrlPressed || native.isMetaPressed)
                    ) {
                        onSaveNow()
                        true
                    } else {
                        false
                    }
                }
                .padding(SlideTokens.Space12),
        ) {
            BasicTextField(
                value = notesDraft,
                onValueChange = onNotesChanged,
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(
                    color = SlideTokens.Ink1,
                    fontSize = SlideTokens.BodySize,
                    fontWeight = SlideTokens.WeightMedium,
                ),
                cursorBrush = SolidColor(SlideTokens.BrandInk),
                decorationBox = { innerTextField ->
                    if (notesDraft.isEmpty()) {
                        Text(
                            text = copy.notesPlaceholder,
                            fontSize = SlideTokens.BodySize,
                            fontWeight = SlideTokens.WeightMedium,
                            color = SlideTokens.Ink3,
                        )
                    }
                    innerTextField()
                },
            )
        }
        val statusText = when {
            savedAtMs != null -> CopyFormat.format(
                copy.notesSaved,
                "time" to SlideTimeFormat.formatHm(savedAtMs),
            )
            saving -> copy.notesSaving
            else -> null
        }
        if (statusText != null) {
            Text(
                text = statusText,
                fontSize = SlideTokens.MetaSize,
                fontWeight = SlideTokens.WeightMedium,
                color = if (savedAtMs != null) SlideTokens.Success else SlideTokens.LaserCyanInk,
                maxLines = 1,
            )
        }
    }
}

private const val NOTES_MIN_HEIGHT_DP: Int = 132
private const val SAVING_INDICATOR_MS: Long = 600L
