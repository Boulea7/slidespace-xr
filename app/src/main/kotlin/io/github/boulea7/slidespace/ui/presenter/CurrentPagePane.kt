package io.github.boulea7.slidespace.ui.presenter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.app.PageLoad
import io.github.boulea7.slidespace.app.SlideState
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface
import io.github.boulea7.slidespace.ui.audience.PageImageProvider
import io.github.boulea7.slidespace.ui.audience.PageImage

/**
 * W2 left 62% current-page pane (WP8 / S05). Renders the SAME
 * [SlideState.pageStates] token as the W1 canvas through the shared
 * [PageImageProvider] (cache token / ref-counted lifecycle), so W1 and W2 show
 * the identical page bitmap. A caption carries the 1-based page indicator.
 */
@Composable
fun CurrentPagePane(
    state: SlideState,
    copy: SlideCopy,
    imageProvider: PageImageProvider,
    modifier: Modifier = Modifier,
) {
    val pageShape = RoundedCornerShape(SlideTokens.RadiusRow)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusPanel),
                fill = SlideTokens.GlassWindow,
                elevation = SlideTokens.ShadowPanelElevation,
            )
            .padding(SlideTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(pageShape)
                .background(SlideTokens.CanvasPaper)
                .border(width = 1.dp, color = SlideTokens.Hairline, shape = pageShape),
        ) {
            val load: PageLoad = state.pageStates[state.currentIndex] ?: PageLoad.Loading
            PageImage(
                load = load,
                pageNumber0Based = state.currentIndex,
                pageCount = state.pageCount,
                copy = copy,
                provider = imageProvider,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Text(
            text = CopyFormat.format(
                copy.pageIndicator,
                "n" to state.currentIndex + 1,
                "N" to state.pageCount,
            ),
            fontSize = SlideTokens.BodySmSize,
            fontWeight = SlideTokens.WeightSemibold,
            color = SlideTokens.BrandInkStrong,
            maxLines = 1,
        )
    }
}
