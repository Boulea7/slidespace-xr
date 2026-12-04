package io.github.boulea7.slidespace.ui.home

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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import io.github.boulea7.slidespace.app.DeckSummary
import io.github.boulea7.slidespace.domain.DeckKind
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface
import io.github.boulea7.slidespace.ui.components.RelativeLabels
import io.github.boulea7.slidespace.ui.components.SlideIconButton
import io.github.boulea7.slidespace.ui.components.SlideIcons
import io.github.boulea7.slidespace.ui.components.SlideTimeFormat
import io.github.boulea7.slidespace.ui.components.slideControlFocusReport

/**
 * S13 recent-deck shelf for the W1 HOME surface. The parent HomeScreen column
 * already owns the vertical scroll, so this is a plain [Column] of full-width
 * glass rows (no LazyColumn): a heading with a count chip followed by one row
 * per library summary in the controller's last-opened order.
 *
 * Each row is a ≥60dp [Role.Button] that reopens the deck
 * (`OpenDeck(id)`); the trailing trash button is an independent
 * [SlideIconButton] that raises the delete confirmation (`DeleteDeck(id)`).
 * The meta line renders the page count and a deterministic-bucket relative
 * open time via [SlideTimeFormat.formatRelative] with the bilingual labels.
 *
 * Pure Compose only (no Spatial container), so Roborazzi renders the real tree
 * at `w1280dp-h720dp-xhdpi` (2560×1440 px).
 */
@Composable
fun RecentDeckShelf(
    decks: List<DeckSummary>,
    copy: SlideCopy,
    nowMs: Long = System.currentTimeMillis(),
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space8),
        ) {
            Text(
                text = copy.homeLibraryHeading,
                fontSize = SlideTokens.SectionSize,
                fontWeight = SlideTokens.WeightSemibold,
                color = SlideTokens.Ink1,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            DeckCountChip(count = decks.size)
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SHELF_ROW_GAP_DP.dp),
        ) {
            decks.forEach { deck ->
                RecentDeckRow(
                    deck = deck,
                    copy = copy,
                    nowMs = nowMs,
                    onOpen = onOpen,
                    onDelete = onDelete,
                )
            }
        }
    }
}

/** Small BrandSoft pill showing the library deck count. */
@Composable
private fun DeckCountChip(count: Int) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(SlideTokens.RadiusPill))
            .background(SlideTokens.BrandSoft)
            .padding(horizontal = SlideTokens.Space12, vertical = CHIP_VERTICAL_PADDING_DP.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = count.toString(),
            fontSize = SlideTokens.MetaSize,
            fontWeight = SlideTokens.WeightSemibold,
            color = SlideTokens.BrandInk,
            maxLines = 1,
        )
    }
}

/** One full-width glass library row: kind tile + name/meta + delete button. */
@Composable
private fun RecentDeckRow(
    deck: DeckSummary,
    copy: SlideCopy,
    nowMs: Long,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val relativeLabels = RelativeLabels(
        justNow = copy.timeJustNow,
        minutesAgo = copy.timeMinutesAgo,
        hoursAgo = copy.timeHoursAgo,
        daysAgo = copy.timeDaysAgo,
    )
    val relativeTime = SlideTimeFormat.formatRelative(
        epochMs = deck.lastOpenedAtEpochMs,
        nowMs = nowMs,
        labels = relativeLabels,
    )
    val meta = CopyFormat.format(
        copy.deckMeta,
        "pages" to deck.pageCount,
        "time" to relativeTime,
    )
    val deleteDescription = CopyFormat.format(copy.deleteDeckA11y, "name" to deck.sourceName)
    val kindIcon = if (deck.kind == DeckKind.SAMPLE) SlideIcons.Sample else SlideIcons.Pdf

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SlideTokens.HitMin)
            .slideControlFocusReport()
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusRow),
                fill = SlideTokens.GlassCard,
                elevation = SlideTokens.ShadowPanelElevation,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = { onOpen(deck.id) },
            )
            .padding(
                horizontal = SlideTokens.Space16,
                vertical = SHELF_ROW_VERTICAL_PADDING_DP.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        Box(
            modifier = Modifier
                .size(DECK_TILE_DP.dp)
                .clip(RoundedCornerShape(SlideTokens.RadiusTile))
                .background(SlideTokens.BrandSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = kindIcon,
                contentDescription = null,
                tint = SlideTokens.BrandInk,
                modifier = Modifier.size(DECK_TILE_ICON_DP.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(META_GAP_DP.dp),
        ) {
            Text(
                text = deck.sourceName,
                fontSize = SlideTokens.BodySize,
                fontWeight = SlideTokens.WeightSemibold,
                color = SlideTokens.Ink1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                fontSize = SlideTokens.MetaSize,
                fontWeight = SlideTokens.WeightMedium,
                color = SlideTokens.Ink3,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SlideIconButton(
            icon = SlideIcons.Trash,
            contentDescription = deleteDescription,
            onClick = { onDelete(deck.id) },
            iconSize = TRASH_ICON_DP,
        )
    }
}

private const val DECK_TILE_DP: Int = 56
private const val DECK_TILE_ICON_DP: Int = 28
private const val TRASH_ICON_DP: Int = 22
private const val SHELF_ROW_GAP_DP: Int = 8
private const val SHELF_ROW_VERTICAL_PADDING_DP: Int = 6
private const val CHIP_VERTICAL_PADDING_DP: Int = 4
private const val META_GAP_DP: Int = 2
