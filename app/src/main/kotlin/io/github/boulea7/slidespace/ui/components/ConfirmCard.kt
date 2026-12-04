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
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface

/**
 * Modal-style destructive confirmation card (WP8 / S13). Two requests share
 * the same glass skeleton, warning tile and Cancel / warm-red Confirm row:
 * - [ConfirmRequest.ClearAllData] states the irreversible whole-data scope
 *   (app copies/notes/stats only; original device files untouched);
 * - [ConfirmRequest.DeleteDeck] names the deck ([deckName], resolved by the
 *   host from `state.decks`; falls back to the first 12 hash chars) and states
 *   that only the in-app copy plus notes/bookmarks/resume data are removed.
 *
 * Confirm uses the warm-red status ink with white text (never a near-black
 * fill); Cancel is the secondary glass button. The destructive action is
 * isolated with a >=24dp gap.
 */
@Composable
fun ConfirmCard(
    confirm: ConfirmRequest?,
    copy: SlideCopy,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    deckName: String? = null,
) {
    val message = when (confirm) {
        is ConfirmRequest.ClearAllData -> copy.clearDataConfirm
        is ConfirmRequest.DeleteDeck -> {
            val name = deckName ?: confirm.hash.take(DECK_NAME_FALLBACK_LENGTH)
            CopyFormat.format(copy.deleteDeckConfirm, "name" to name)
        }
        null -> return
    }
    ConfirmCardSkeleton(
        message = message,
        copy = copy,
        onConfirm = onConfirm,
        onCancel = onCancel,
        modifier = modifier,
    )
}

/** Shared card skeleton: warning tile + centered message + Cancel/Confirm row. */
@Composable
private fun ConfirmCardSkeleton(
    message: String,
    copy: SlideCopy,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            text = message,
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

/** Hash prefix used as the confirm card name when no library summary resolves. */
private const val DECK_NAME_FALLBACK_LENGTH: Int = 12
