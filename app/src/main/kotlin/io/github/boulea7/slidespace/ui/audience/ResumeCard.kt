package io.github.boulea7.slidespace.ui.audience

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface
import io.github.boulea7.slidespace.ui.components.SlideGlassButton
import io.github.boulea7.slidespace.ui.components.SlideIcons
import io.github.boulea7.slidespace.ui.components.SlidePrimaryButton
import io.github.boulea7.slidespace.ui.components.requestDefaultFocusSafely

/**
 * Non-blocking resume prompt (SPEC S12 / WP7). Shown as a glass card over the
 * already-rendered page 0 when a valid resume position exists. The primary
 * "Resume" action takes the default focus so Enter/gaze-pinch continues at the
 * remembered page; "Start from beginning" dismisses the prompt and renders
 * page 1.
 */
@Composable
fun ResumeCard(
    resumePromptPage0Based: Int,
    copy: SlideCopy,
    onResume: (Int) -> Unit,
    onStartFromFirst: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resumeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        resumeFocus.requestDefaultFocusSafely()
    }
    Column(
        modifier = modifier
            .fillMaxWidth(0.82f)
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusWindow),
                fill = SlideTokens.GlassStrong,
                elevation = SlideTokens.ShadowFloatElevation,
            )
            .padding(SlideTokens.Space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space16),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
        ) {
            Icon(
                imageVector = SlideIcons.Timer,
                contentDescription = null,
                tint = SlideTokens.BrandInk,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = CopyFormat.format(copy.resumePrompt, "n" to resumePromptPage0Based + 1),
                fontSize = SlideTokens.CardTitleSize,
                fontWeight = SlideTokens.WeightSemibold,
                color = SlideTokens.Ink1,
                textAlign = TextAlign.Center,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SlidePrimaryButton(
                text = copy.resumeConfirm,
                onClick = { onResume(resumePromptPage0Based) },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(resumeFocus),
            )
            SlideGlassButton(
                text = copy.resumeFromStart,
                onClick = onStartFromFirst,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
