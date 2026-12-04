package io.github.boulea7.slidespace.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.app.ConfirmRequest
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface

/**
 * Modal-style destructive confirmation card (WP8 / S14). The P0 Settings flow
 * only raises [ConfirmRequest.ClearAllData]; the card states the irreversible
 * scope (app copies/notes/stats only; original device files untouched) and
 * isolates the destructive confirm action with a ≥24dp gap. Confirm uses the
 * warm-red status ink with white text (never a near-black fill); Cancel is the
 * secondary glass button.
 */
@Composable
fun ConfirmCard(
    confirm: ConfirmRequest?,
    copy: SlideCopy,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (confirm !is ConfirmRequest.ClearAllData) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusWindow),
                fill = SlideTokens.GlassStrong,
                elevation = SlideTokens.ShadowFloatElevation,
            )
            .padding(SlideTokens.Space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space16),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .slideGlassSurface(
                    shape = RoundedCornerShape(SlideTokens.RadiusIcon),
                    fill = SlideTokens.LaserRed.copy(alpha = 0.12f),
                    elevation = SlideTokens.ShadowControlElevation,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SlideIcons.Warning,
                contentDescription = null,
                tint = SlideTokens.LaserRedInk,
                modifier = Modifier.size(34.dp),
            )
        }
        Text(
            text = copy.clearDataConfirm,
            fontSize = SlideTokens.BodySize,
            fontWeight = SlideTokens.WeightMedium,
            color = SlideTokens.Ink1,
            textAlign = TextAlign.Center,
        )
        // Destructive isolation gap (>= 24dp) before the action row.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = SlideTokens.DestructiveGap - SlideTokens.Space16),
            horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SlideGlassButton(
                text = copy.cancel,
                onClick = onCancel,
                modifier = Modifier.weight(1f),
            )
            SlideDestructiveButton(
                text = copy.confirm,
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Solid warm-red destructive button with white text and a 60dp minimum height. */
@Composable
private fun SlideDestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val container = if (pressed) SlideTokens.LaserRedInk else SlideTokens.LaserRed
    Box(
        modifier = modifier
            .slideControlFocusReport()
            .heightIn(min = SlideTokens.HitMin)
            .clip(RoundedCornerShape(SlideTokens.RadiusControl))
            .background(container)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = SlideTokens.Space24, vertical = SlideTokens.Space12),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = SlideTokens.BodySize,
            fontWeight = SlideTokens.WeightSemibold,
            color = SlideTokens.InkOnBrand,
            maxLines = 1,
        )
    }
}
