package io.github.boulea7.slidespace.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.app.ImportProgress
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.components.SlideCard

/**
 * Import progress bar (WP7 / S01/S03). Driven by the controller's
 * [ImportProgress] (done/total). When the sample generator reports no total yet
 * (code-generated PDF build) the localized "preparing sample" line is shown with
 * an indeterminate-style animated-free track at a fixed brand fill.
 */
@Composable
fun ImportBar(
    progress: ImportProgress,
    copy: SlideCopy,
    modifier: Modifier = Modifier,
) {
    val hasTotal = progress.total > 0
    val fraction = if (hasTotal) {
        (progress.done.toFloat() / progress.total.toFloat()).coerceIn(0f, 1f)
    } else {
        0.18f
    }
    val label = if (hasTotal) {
        CopyFormat.format(copy.importProgress, "done" to progress.done, "total" to progress.total)
    } else {
        copy.samplePreparing
    }
    SlideCard(
        modifier = modifier.fillMaxWidth(),
        padding = SlideTokens.Space20,
        shape = RoundedCornerShape(SlideTokens.RadiusPanel),
        fill = SlideTokens.GlassStrong,
        elevation = SlideTokens.ShadowFloatElevation,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SlideTokens.Space12)) {
            Text(
                text = label,
                fontSize = SlideTokens.BodySize,
                fontWeight = SlideTokens.WeightSemibold,
                color = SlideTokens.BrandInkStrong,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(SlideTokens.RadiusPill))
                    .background(SlideTokens.Track),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(10.dp)
                        .clip(RoundedCornerShape(SlideTokens.RadiusPill))
                        .background(SlideTokens.BrandInk),
                )
            }
        }
    }
}
