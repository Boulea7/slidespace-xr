package io.github.boulea7.slidespace.ui.audience

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface
import io.github.boulea7.slidespace.ui.components.SlideGlassButton
import io.github.boulea7.slidespace.ui.components.SlideIcons

@Composable
fun BlankVeilOverlay(
    copy: SlideCopy,
    riskAcknowledged: Boolean,
    onAcknowledgeRisk: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(SlideTokens.RadiusRow)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SlideTokens.BlankVeilFill)
            .background(
                Brush.linearGradient(
                    0.00f to Color.White.copy(alpha = 0.90f),
                    0.38f to Color.White.copy(alpha = 0.30f),
                    1.00f to Color.White.copy(alpha = 0.0f),
                ),
            )
            .border(width = 1.dp, brush = SlideTokens.EdgeLight, shape = shape),
    ) {
        if (!riskAcknowledged) {
            VeilRiskCard(
                copy = copy,
                onAcknowledgeRisk = onAcknowledgeRisk,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            VeilOnHintPill(
                copy = copy,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun VeilRiskCard(
    copy: SlideCopy,
    onAcknowledgeRisk: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth(0.62f)
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusWindow),
                fill = SlideTokens.GlassStrong,
                elevation = SlideTokens.ShadowFloatElevation,
            )
            .padding(SlideTokens.Space32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space16),
    ) {
        Icon(
            imageVector = SlideIcons.Warning,
            contentDescription = null,
            tint = SlideTokens.LaserRedInk,
            modifier = Modifier.size(36.dp),
        )
        Text(
            text = copy.veilRisk,
            fontSize = SlideTokens.BodySize,
            fontWeight = SlideTokens.WeightMedium,
            color = SlideTokens.Ink1,
            textAlign = TextAlign.Center,
        )
        SlideGlassButton(
            text = copy.veilRiskAck,
            onClick = onAcknowledgeRisk,
            leadingIcon = SlideIcons.Check,
            modifier = Modifier.fillMaxWidth(0.5f),
        )
    }
}

@Composable
private fun VeilOnHintPill(
    copy: SlideCopy,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth(0.72f)
            .padding(bottom = SlideTokens.Space48)
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusPill),
                fill = SlideTokens.GlassPill,
                elevation = SlideTokens.ShadowChromeElevation,
            )
            .padding(horizontal = SlideTokens.Space24, vertical = SlideTokens.Space12),
            contentAlignment = Alignment.Center,
    ) {
        Text(
            text = copy.blankVeilOnHint,
            fontSize = SlideTokens.BodySmSize,
            fontWeight = SlideTokens.WeightSemibold,
            color = SlideTokens.BrandInkStrong,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}
