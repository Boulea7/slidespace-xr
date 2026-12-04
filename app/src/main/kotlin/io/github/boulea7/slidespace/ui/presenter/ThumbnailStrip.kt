package io.github.boulea7.slidespace.ui.presenter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.app.PageLoad
import io.github.boulea7.slidespace.app.SlideState
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.audience.PageImageProvider
import io.github.boulea7.slidespace.ui.audience.PageImage
import io.github.boulea7.slidespace.ui.components.slideControlFocusReport

/**
 * W2 thumbnail strip (WP8 / S09). Each item is a 120x68dp thumbnail with its
 * 1-based page number; the current page gets a 2dp BrandInk rim and bold number.
 * `LazyRow` keys items by index so rapid jumps never misplace tiles. Every tile
 * is a focusable button (Tab reaches the strip, Enter/Space jumps) with a
 * localized jump semantics action. [bookmarkedPages] is the persisted bookmark
 * set; in the P0 cut it is always empty and no bookmark glyph is drawn (S11).
 */
@Composable
fun ThumbnailStrip(
    state: SlideState,
    copy: SlideCopy,
    imageProvider: PageImageProvider,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier,
    thumbLoads: Map<Int, PageLoad> = state.pageStates,
    bookmarkedPages: Set<Int> = emptySet(),
) {
    val count = state.pageCount
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = SlideTokens.Space4),
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        itemsIndexed(
            items = (0 until count).toList(),
            key = { index, _ -> index },
        ) { _, index ->
            ThumbTile(
                index = index,
                isCurrent = index == state.currentIndex,
                isBookmarked = index in bookmarkedPages,
                load = thumbLoads[index] ?: PageLoad.Loading,
                pageCount = count,
                copy = copy,
                imageProvider = imageProvider,
                onJump = { onJump(index) },
            )
        }
    }
}

@Composable
private fun ThumbTile(
    index: Int,
    isCurrent: Boolean,
    isBookmarked: Boolean,
    load: PageLoad,
    pageCount: Int,
    copy: SlideCopy,
    imageProvider: PageImageProvider,
    onJump: () -> Unit,
) {
    val shape = RoundedCornerShape(SlideTokens.RadiusTile)
    val interaction = remember { MutableInteractionSource() }
    val pageLabel = CopyFormat.format(copy.pageIndicator, "n" to index + 1, "N" to pageCount)
    Column(
        modifier = Modifier
            .width(THUMB_WIDTH_DP.dp)
            .slideControlFocusReport()
            .semantics {
                contentDescription = pageLabel
                onClick(label = pageLabel) {
                    onJump()
                    true
                }
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onJump,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space4),
    ) {
        Box(
            modifier = Modifier
                .width(THUMB_WIDTH_DP.dp)
                .height(THUMB_HEIGHT_DP.dp)
                .clip(shape)
                .background(SlideTokens.CanvasPaper)
                .then(
                    if (isCurrent) {
                        Modifier.border(width = CURRENT_RIM_DP.dp, color = SlideTokens.BrandInk, shape = shape)
                    } else {
                        Modifier.border(width = 1.dp, color = SlideTokens.Hairline, shape = shape)
                    },
                ),
        ) {
            PageImage(
                load = load,
                pageNumber0Based = index,
                pageCount = pageCount,
                copy = copy,
                provider = imageProvider,
                modifier = Modifier.fillMaxWidth().height(THUMB_HEIGHT_DP.dp),
            )
            // Bookmark glyph is intentionally not rendered in P0 (S11).
            @Suppress("UNUSED_EXPRESSION") isBookmarked
        }
        Text(
            text = "${index + 1}",
            fontSize = SlideTokens.MetaSize,
            fontWeight = if (isCurrent) SlideTokens.WeightBold else SlideTokens.WeightMedium,
            color = if (isCurrent) SlideTokens.BrandInk else SlideTokens.Ink2,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            modifier = Modifier.padding(bottom = SlideTokens.Space4),
        )
    }
}

private const val THUMB_WIDTH_DP: Int = 120
private const val THUMB_HEIGHT_DP: Int = 68
private const val CURRENT_RIM_DP: Int = 2
