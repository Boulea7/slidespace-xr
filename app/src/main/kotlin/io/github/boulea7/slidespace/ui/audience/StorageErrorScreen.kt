package io.github.boulea7.slidespace.ui.audience

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface
import io.github.boulea7.slidespace.ui.components.SlideIcons
import io.github.boulea7.slidespace.ui.components.SlidePrimaryButton

/**
 * Full-screen storage-unwritable error (WP7 empty/error contract). Shown by the
 * window host when the private data directory cannot be created/written; the
 * retry action re-runs the bootstrap layout probe ([io.github.boulea7.slidespace.platform.AppBootstrap]).
 * No permission is requested and the app never crashes.
 */
@Composable
fun StorageErrorScreen(
    copy: SlideCopy,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(SlideTokens.Paper1, SlideTokens.Paper0),
                ),
            )
            .padding(SlideTokens.Space32),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .slideGlassSurface(
                    shape = RoundedCornerShape(SlideTokens.RadiusWindow),
                    fill = SlideTokens.GlassStrong,
                    elevation = SlideTokens.ShadowPanelElevation,
                )
                .padding(horizontal = SlideTokens.Space48, vertical = SlideTokens.Space40),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SlideTokens.Space20),
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .slideGlassSurface(
                        shape = RoundedCornerShape(SlideTokens.RadiusWindow),
                        fill = SlideTokens.LaserRed.copy(alpha = 0.12f),
                        elevation = SlideTokens.ShadowControlElevation,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SlideIcons.Warning,
                    contentDescription = null,
                    tint = SlideTokens.LaserRedInk,
                    modifier = Modifier.size(48.dp),
                )
            }
            Text(
                text = copy.storageUnwritable,
                fontSize = SlideTokens.SectionSize,
                fontWeight = SlideTokens.WeightSemibold,
                color = SlideTokens.Ink1,
                textAlign = TextAlign.Center,
            )
            SlidePrimaryButton(
                text = copy.retry,
                leadingIcon = SlideIcons.Check,
                onClick = onRetry,
                modifier = Modifier.padding(top = SlideTokens.Space8),
            )
        }
    }
}
