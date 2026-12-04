package io.github.boulea7.slidespace.ui.audience

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.app.PageLoad
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.render.CacheEntry
import io.github.boulea7.slidespace.render.PdfDeckRenderer
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.components.SlideIcons

/**
 * Resolves a controller [PageLoad.Ready.token] to a Compose [ImageBitmap] and
 * owns the cache in-use / release lifecycle. The production implementation is
 * backed by the WP6 [PdfDeckRenderer] byte-bounded caches; Roborazzi fixtures
 * inject a deterministic synthetic provider so the real [PageImage] tree is
 * rendered without PdfRenderer (which cannot run on the plain JVM).
 */
interface PageImageProvider {
    /** Bitmap backing [token], or null when the token carries no decodable bitmap. */
    fun bitmapFor(token: Any?): ImageBitmap?

    /** Mark a token as actively referenced by a composed image. */
    fun retain(token: Any?) {}

    /** Release a token after its image is replaced or the composable leaves. */
    fun release(token: Any?) {}
}

/** Provider that never yields a bitmap (renders the skeleton/placeholder path). */
object EmptyPageImageProvider : PageImageProvider {
    override fun bitmapFor(token: Any?): ImageBitmap? = null
}

/**
 * Production [PageImageProvider] over the process [PdfDeckRenderer]. Retain/
 * release are reference counted per token so W1 and W2 showing the same page
 * token concurrently only clears the cache `inUse` flag / recycles the bitmap
 * when the last consumer disposes.
 */
class RendererPageImageProvider(
    private val renderer: PdfDeckRenderer,
) : PageImageProvider {

    private val retainCounts = HashMap<Any, Int>()

    @Synchronized
    override fun bitmapFor(token: Any?): ImageBitmap? = when (token) {
        is CacheEntry -> token.bitmap.asImageBitmap()
        is PdfDeckRenderer.DirectPageToken -> token.bitmap.asImageBitmap()
        else -> null
    }

    @Synchronized
    override fun retain(token: Any?) {
        if (token == null) return
        retainCounts[token] = (retainCounts[token] ?: 0) + 1
        (token as? CacheEntry)?.inUse = true
    }

    @Synchronized
    override fun release(token: Any?) {
        if (token == null) return
        val remaining = (retainCounts[token] ?: 1) - 1
        if (remaining > 0) {
            retainCounts[token] = remaining
            return
        }
        retainCounts.remove(token)
        renderer.releaseToken(token)
    }
}

/**
 * Renders one page slot from the single [PageLoad] state:
 * - [PageLoad.Loading]: cool-white skeleton with the 1-based page number;
 * - [PageLoad.Failed]: light placeholder with the bilingual failure sentence;
 * - [PageLoad.Ready]: the cached bitmap via [provider], fitted without crop.
 */
@Composable
fun PageImage(
    load: PageLoad,
    pageNumber0Based: Int,
    pageCount: Int,
    copy: SlideCopy,
    provider: PageImageProvider,
    modifier: Modifier = Modifier,
) {
    when (load) {
        PageLoad.Loading -> PageSkeleton(pageNumber0Based = pageNumber0Based, pageCount = pageCount, copy = copy, modifier = modifier)
        PageLoad.Failed -> PageFailedPlaceholder(pageNumber0Based = pageNumber0Based, copy = copy, modifier = modifier)
        is PageLoad.Ready -> {
            val token = load.token
            val bitmap = remember(token, provider) { provider.bitmapFor(token) }
            DisposableEffect(token, provider) {
                provider.retain(token)
                onDispose { provider.release(token) }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = CopyFormat.format(
                        copy.pageIndicator,
                        "n" to pageNumber0Based + 1,
                        "N" to pageCount,
                    ),
                    contentScale = ContentScale.Fit,
                    modifier = modifier.fillMaxSize(),
                )
            } else {
                PageSkeleton(pageNumber0Based = pageNumber0Based, pageCount = pageCount, copy = copy, modifier = modifier)
            }
        }
    }
}

/** Deterministic loading skeleton: paper plate, shimmer bars and page number. */
@Composable
private fun PageSkeleton(
    pageNumber0Based: Int,
    pageCount: Int,
    copy: SlideCopy,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SlideTokens.CanvasPaper),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
            modifier = Modifier.padding(SlideTokens.Space32),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 180.dp, height = 26.dp)
                    .clip(RoundedCornerShape(SlideTokens.RadiusControl))
                    .background(SlideTokens.Track),
            )
            Box(
                modifier = Modifier
                    .size(width = 320.dp, height = 14.dp)
                    .clip(RoundedCornerShape(SlideTokens.RadiusPill))
                    .background(SlideTokens.Track),
            )
            Box(
                modifier = Modifier
                    .size(width = 260.dp, height = 14.dp)
                    .clip(RoundedCornerShape(SlideTokens.RadiusPill))
                    .background(SlideTokens.Track),
            )
            Text(
                text = CopyFormat.format(
                    copy.pageIndicator,
                    "n" to pageNumber0Based + 1,
                    "N" to pageCount,
                ),
                fontSize = SlideTokens.BodySmSize,
                fontWeight = SlideTokens.WeightMedium,
                color = SlideTokens.Ink3,
            )
        }
    }
}

/** Per-page failure placeholder with the bilingual reason and warning glyph. */
@Composable
private fun PageFailedPlaceholder(
    pageNumber0Based: Int,
    copy: SlideCopy,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SlideTokens.Paper1),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SlideTokens.Space16),
            modifier = Modifier.padding(horizontal = SlideTokens.Space48, vertical = SlideTokens.Space32),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(SlideTokens.RadiusIcon))
                    .background(SlideTokens.LaserRed.copy(alpha = 0.12f)),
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
                text = CopyFormat.format(copy.pageRenderFailed, "n" to pageNumber0Based + 1),
                fontSize = SlideTokens.BodySize,
                fontWeight = SlideTokens.WeightMedium,
                color = SlideTokens.Ink2,
                textAlign = TextAlign.Center,
            )
        }
    }
}
