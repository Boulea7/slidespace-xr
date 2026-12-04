package io.github.boulea7.slidespace.ui.presenter

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface
import io.github.boulea7.slidespace.ui.components.SlideIconButton
import io.github.boulea7.slidespace.ui.components.SlideIcons
import io.github.boulea7.slidespace.ui.components.slideControlFocusReport

/**
 * S11 bookmark list panel (W2 presenter overlay). A 380dp-wide strong white
 * glass card (max height 480dp) anchored TopEnd under the title bar: header
 * with the original Bookmark glyph, localized title and close button; an
 * empty state with the K-key hint; otherwise a scrollable, sorted list of
 * bookmark rows. Each row is a ≥60dp Role.Button that jumps to the page and
 * closes the panel; the trailing trash button removes that bookmark
 * independently (dispatched as [io.github.boulea7.slidespace.app.SlideIntent.ToggleBookmarkAt]).
 *
 * Pure Compose only (no Spatial container), so Roborazzi renders the real
 * leaf tree at `w420dp-h560dp-xhdpi` (840×1120 px).
 */
@Composable
fun BookmarkPanel(
    bookmarks: Set<Int>,
    pageCount: Int,
    copy: SlideCopy,
    onJump: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(BOOKMARK_PANEL_WIDTH_DP.dp)
            .heightIn(max = BOOKMARK_PANEL_MAX_HEIGHT_DP.dp)
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusPanel),
                // Solid white fill (alpha 1): the panel floats over the notes/timer
                // column, and a 96% glass lets that text ghost through the rows.
                fill = SlideTokens.GlassStrong.copy(alpha = 1f),
                elevation = SlideTokens.ShadowFloatElevation,
            )
            .padding(SlideTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space8),
        ) {
            Icon(
                imageVector = SlideIcons.Bookmark,
                contentDescription = null,
                tint = SlideTokens.BrandInkStrong,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = copy.bookmarkPanelTitle,
                fontSize = SlideTokens.SectionSize,
                fontWeight = SlideTokens.WeightSemibold,
                color = SlideTokens.Ink1,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SlideIconButton(
                icon = SlideIcons.Close,
                contentDescription = copy.close,
                onClick = onClose,
                iconSize = 22,
            )
        }

        if (bookmarks.isEmpty()) {
            Text(
                text = copy.bookmarkPanelEmpty,
                fontSize = SlideTokens.BodySmSize,
                fontWeight = SlideTokens.WeightMedium,
                color = SlideTokens.Ink2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = SlideTokens.Space8,
                        vertical = SlideTokens.Space16,
                    ),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
            ) {
                bookmarks.sorted().forEach { index ->
                    BookmarkRow(
                        index = index,
                        copy = copy,
                        onJump = onJump,
                        onRemove = onRemove,
                    )
                }
            }
        }
    }
}

/** One sorted bookmark row: brand-soft bookmark tile + label + remove button. */
@Composable
private fun BookmarkRow(
    index: Int,
    copy: SlideCopy,
    onJump: (Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pageNumber = index + 1
    val rowLabel = CopyFormat.format(copy.bookmarkRowLabel, "n" to pageNumber)
    val removeDescription = CopyFormat.format(copy.deleteBookmarkA11y, "n" to pageNumber)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SlideTokens.HitMin)
            .slideControlFocusReport()
            .clip(RoundedCornerShape(SlideTokens.RadiusRow))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = { onJump(index) },
            )
            .padding(horizontal = SlideTokens.Space12, vertical = SlideTokens.Space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        Box(
            modifier = Modifier
                .size(BOOKMARK_TILE_DP.dp)
                .clip(RoundedCornerShape(SlideTokens.RadiusIcon))
                .background(SlideTokens.BrandSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SlideIcons.Bookmark,
                contentDescription = null,
                tint = SlideTokens.BrandInk,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = rowLabel,
            fontSize = SlideTokens.BodySmSize,
            fontWeight = SlideTokens.WeightMedium,
            color = SlideTokens.Ink1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        SlideIconButton(
            icon = SlideIcons.Trash,
            contentDescription = removeDescription,
            onClick = { onRemove(index) },
            iconSize = 22,
        )
    }
}

private const val BOOKMARK_PANEL_WIDTH_DP: Int = 380
private const val BOOKMARK_PANEL_MAX_HEIGHT_DP: Int = 480
private const val BOOKMARK_TILE_DP: Int = 48
