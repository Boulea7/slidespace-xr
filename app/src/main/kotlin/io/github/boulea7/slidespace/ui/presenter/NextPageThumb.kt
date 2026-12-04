package io.github.boulea7.slidespace.ui.presenter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import io.github.boulea7.slidespace.ui.audience.PageImageProvider
import io.github.boulea7.slidespace.ui.audience.PageImage

/**
 * W2 next-page preview (WP8 / S05). A fixed 360dp-wide 16:9 thumbnail slot for
 * `currentIndex + 1`; the production render pipeline requests this as a THUMB
 * pool render (`wantThumb = true`, 16 MB byte budget) while the component itself
 * resolves the published token through the shared [PageImageProvider]. Loading
 * and failed states use the localized thumb_loading / thumb_failed copy plus the
 * page number.
 */
@Composable
fun NextPageThumb(
    state: SlideState,
    copy: SlideCopy,
    imageProvider: PageImageProvider,
    modifier: Modifier = Modifier,
) {
    val nextIndex = state.currentIndex + 1
    val hasNext = nextIndex in 0 until state.pageCount
    val shape = RoundedCornerShape(SlideTokens.RadiusTile)
    Column(
        modifier = modifier.width(NEXT_THUMB_WIDTH_DP.dp),
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space8),
    ) {
        Text(
            text = copy.nextPageThumb,
            fontSize = SlideTokens.BodySmSize,
            fontWeight = SlideTokens.WeightSemibold,
            color = SlideTokens.Ink2,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .width(NEXT_THUMB_WIDTH_DP.dp)
                .height(NEXT_THUMB_HEIGHT_DP.dp)
                .clip(shape)
                .background(SlideTokens.CanvasPaper)
                .border(width = 1.dp, color = SlideTokens.Hairline, shape = shape),
        ) {
            if (hasNext) {
                val load: PageLoad = state.pageStates[nextIndex] ?: PageLoad.Loading
                PageImage(
                    load = load,
                    pageNumber0Based = nextIndex,
                    pageCount = state.pageCount,
                    copy = copy,
                    provider = imageProvider,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().background(SlideTokens.Paper1),
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                ) {
                    Text(
                        text = copy.lastPage,
                        fontSize = SlideTokens.BodySmSize,
                        fontWeight = SlideTokens.WeightMedium,
                        color = SlideTokens.Ink3,
                    )
                }
            }
        }
        Text(
            text = if (hasNext) {
                CopyFormat.format(copy.pageIndicator, "n" to nextIndex + 1, "N" to state.pageCount)
            } else {
                CopyFormat.format(copy.pageIndicator, "n" to state.currentIndex + 1, "N" to state.pageCount)
            },
            fontSize = SlideTokens.MetaSize,
            fontWeight = SlideTokens.WeightMedium,
            color = SlideTokens.Ink3,
            maxLines = 1,
        )
    }
}

private const val NEXT_THUMB_WIDTH_DP: Int = 360
private const val NEXT_THUMB_HEIGHT_DP: Int = 203
