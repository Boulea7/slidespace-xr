package io.github.boulea7.slidespace.ui.presenter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.app.SlideIntent
import io.github.boulea7.slidespace.app.SlideState
import io.github.boulea7.slidespace.app.ports.HapticPort
import io.github.boulea7.slidespace.app.ports.NoopHapticPort
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.components.SlideIconButton
import io.github.boulea7.slidespace.ui.components.SlideIcons
import io.github.boulea7.slidespace.ui.components.SlideTimeFormat
import io.github.boulea7.slidespace.tokens.slideGlassSurface

/**
 * W2 per-page timer card (WP8 / S07). Shows the same [SlideState.timer]
 * snapshot as the W1 capsule (mm:ss, monospace equal-width digits), the target
 * seconds per page and, once accumulated time exceeds the target (or the
 * controller-published [io.github.boulea7.slidespace.domain.TimerSnapshot.overtimeSec]
 * is positive), the overtime sentence and the OvertimeRed colour for both the
 * digits and the label. Pause/resume (T) and reset (R) are 64dp visual / 60dp
 * target icon buttons with localized content descriptions.
 */
@Composable
fun TimerCard(
    state: SlideState,
    copy: SlideCopy,
    onDispatch: (SlideIntent) -> Unit,
    modifier: Modifier = Modifier,
    haptics: HapticPort = NoopHapticPort,
    hapticsEnabled: Boolean = true,
) {
    val target = state.settings.timerTargetSeconds
    val overtimeSeconds = state.timer.overtimeSec.takeIf { it > 0L }
        ?: (state.timer.accumulatedMs / MILLIS_PER_SECOND - target.toLong()).coerceAtLeast(0L)
    val overtime = overtimeSeconds > 0L
    val timeColor = if (overtime) SlideTokens.OvertimeRed else SlideTokens.BrandInk
    val labelColor = if (overtime) SlideTokens.LaserRedInk else SlideTokens.Ink3

    // Fire the overtime cue on the rising edge only (WP8 port; WP9 hardware).
    LaunchedEffect(overtime) {
        if (overtime && hapticsEnabled) haptics.overtime()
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space8),
        ) {
            Icon(
                imageVector = SlideIcons.Timer,
                contentDescription = copy.timerA11y,
                tint = timeColor,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = copy.timerA11y,
                fontSize = SlideTokens.MetaSize,
                fontWeight = FontWeight.Medium,
                color = labelColor,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = SlideTimeFormat.formatMmSs(state.timer.accumulatedMs),
                fontSize = SlideTokens.DisplaySize,
                fontWeight = SlideTokens.WeightBold,
                color = timeColor,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
            )
        }

        Text(
            text = CopyFormat.format(copy.timerTarget, "target" to target),
            fontSize = SlideTokens.MetaSize,
            fontWeight = FontWeight.Medium,
            color = SlideTokens.Ink2,
            maxLines = 1,
        )

        if (overtime) {
            Text(
                text = CopyFormat.format(copy.timerOvertime, "s" to overtimeSeconds),
                fontSize = SlideTokens.BodySmSize,
                fontWeight = SlideTokens.WeightSemibold,
                color = SlideTokens.LaserRedInk,
                maxLines = 1,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SlideIconButton(
                icon = if (state.timer.running) SlideIcons.Pause else SlideIcons.Play,
                contentDescription = if (state.timer.running) copy.timerPause else copy.timerResume,
                onClick = { onDispatch(SlideIntent.TimerPauseToggle) },
                modifier = Modifier.weight(1f),
            )
            SlideIconButton(
                icon = SlideIcons.Reset,
                contentDescription = copy.timerReset,
                onClick = { onDispatch(SlideIntent.ResetPageTimer) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private const val MILLIS_PER_SECOND: Long = 1_000L
