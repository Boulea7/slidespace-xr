package io.github.boulea7.slidespace.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.app.StatusBanner
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface

/**
 * Map a controller [StatusBanner.key] (a stable string-table key emitted by the
 * controller/ports) to the localized sentence. Unknown keys fall back to the
 * generic ready copy rather than rendering a raw key or crashing.
 */
fun SlideCopy.bannerText(banner: StatusBanner): String = when (banner.key) {
    KEY_PDF_OPEN_FAILED -> pdfOpenFailed
    KEY_IMPORT_FAILED -> importFailed
    KEY_DECK_NOT_FOUND -> deckNotFound
    KEY_NOTES_CORRUPT_RECOVERED -> notesCorruptRecovered
    KEY_PAGE_RENDER_FAILED ->
        CopyFormat.format(pageRenderFailed, "n" to (banner.params["n"] ?: 1))
    else -> statusReady
}

const val KEY_PDF_OPEN_FAILED: String = "pdf_open_failed"
const val KEY_IMPORT_FAILED: String = "import_failed"
const val KEY_DECK_NOT_FOUND: String = "deck_not_found"
const val KEY_NOTES_CORRUPT_RECOVERED: String = "notes_corrupt_recovered"
const val KEY_PAGE_RENDER_FAILED: String = "page_render_failed"

/**
 * Non-blocking top status banner (SPEC: errors are inline/banners, never modal
 * popups during a show). A white liquid-glass pill with a warning glyph, the
 * localized sentence and a 60dp close target that dispatches DismissBanner.
 */
@Composable
fun StatusBannerView(
    banner: StatusBanner?,
    copy: SlideCopy,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (banner == null) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .slideGlassSurface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(SlideTokens.RadiusRow),
                fill = SlideTokens.GlassStrong,
                elevation = SlideTokens.ShadowFloatElevation,
            )
            .padding(start = SlideTokens.Space16, end = SlideTokens.Space8, top = SlideTokens.Space8, bottom = SlideTokens.Space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        Icon(
            imageVector = SlideIcons.Warning,
            contentDescription = null,
            tint = SlideTokens.LaserRedInk,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = copy.bannerText(banner),
            fontSize = SlideTokens.BodySmSize,
            fontWeight = SlideTokens.WeightMedium,
            color = SlideTokens.Ink1,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        SlideIconButton(
            icon = SlideIcons.Close,
            contentDescription = copy.close,
            onClick = onDismiss,
            iconSize = 20,
        )
    }
}
