package io.github.boulea7.slidespace.screenshot

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.boulea7.slidespace.app.ImportProgress
import io.github.boulea7.slidespace.app.PageLoad
import io.github.boulea7.slidespace.app.SlideSettings
import io.github.boulea7.slidespace.app.SlideState
import io.github.boulea7.slidespace.app.StatusBanner
import io.github.boulea7.slidespace.domain.DeckKind
import io.github.boulea7.slidespace.domain.SlideDeck
import io.github.boulea7.slidespace.domain.TimerSnapshot
import io.github.boulea7.slidespace.domain.UriKind
import io.github.boulea7.slidespace.i18n.AppLanguage
import io.github.boulea7.slidespace.ui.audience.PageImageProvider
import io.github.boulea7.slidespace.ui.components.KEY_PAGE_RENDER_FAILED

/**
 * Deterministic fixture states + a synthetic [PageImageProvider] for the WP7
 * Roborazzi leaf frames. PdfRenderer/PdfDocument cannot run on the plain JVM
 * (hard rule 4), so the deck frames feed [PageLoad.Ready] tokens backed by
 * pixel-pattern bitmaps generated with [Bitmap.setPixels] (no Canvas
 * rasterization dependency); the real [PageImage] / [SlideCanvas] tree is what
 * gets rendered.
 */
object StoreScreenFixtures {

    const val AUDIENCE_QUALIFIERS: String = "w1280dp-h720dp-xhdpi"
    const val AUDIENCE_WIDTH_PX: Int = 1280 * 2
    const val AUDIENCE_HEIGHT_PX: Int = 720 * 2

    const val DECK_PAGE_COUNT: Int = 12
    const val CURRENT_INDEX: Int = 3
    const val RESUME_PAGE: Int = 5
    const val IMPORT_DONE: Int = 3
    const val IMPORT_TOTAL: Int = 12

    private val fixtureDeck: SlideDeck = SlideDeck(
        id = "fixture-sha256-0123456789abcdef",
        kind = DeckKind.SAMPLE,
        sourceName = "10-Minute Spatial Slides.pdf",
        pageCount = DECK_PAGE_COUNT,
        sizeBytes = 1_842_000L,
        uriKind = UriKind.ASSET_SAMPLE,
    )

    /** HOME zh: brand row, dual CTAs, visible guide bar. */
    fun homeZh(): SlideState = SlideState(
        language = AppLanguage.ZH,
        settings = SlideSettings(language = AppLanguage.ZH, guideBarDismissed = false),
    )

    /** HOME en: same frame in English with the target-language label 中文. */
    fun homeEn(): SlideState = SlideState(
        language = AppLanguage.EN,
        settings = SlideSettings(language = AppLanguage.EN, guideBarDismissed = false),
    )

    /** HOME importing: ImportBar at 3/12. */
    fun homeImportZh(): SlideState = homeZh().copy(
        phase = io.github.boulea7.slidespace.app.Phase.IMPORTING,
        importProgress = ImportProgress(done = IMPORT_DONE, total = IMPORT_TOTAL),
    )

    /** DECK zh: 12 pages, current index 3 (page 4) Ready, overtime timer. */
    fun deckZh(): SlideState = SlideState(
        phase = io.github.boulea7.slidespace.app.Phase.DECK,
        language = AppLanguage.ZH,
        settings = SlideSettings(language = AppLanguage.ZH, timerTargetSeconds = 60),
        deck = fixtureDeck,
        currentIndex = CURRENT_INDEX,
        pageStates = mapOf(
            CURRENT_INDEX to PageLoad.Ready(
                token = FixturePageToken(index = CURRENT_INDEX, widthPx = PAGE_WIDTH_PX, heightPx = PAGE_HEIGHT_PX),
                widthPx = PAGE_WIDTH_PX,
                heightPx = PAGE_HEIGHT_PX,
            ),
        ),
        timer = TimerSnapshot(
            pageIndex = CURRENT_INDEX,
            accumulatedMs = OVERTIME_MS,
            running = true,
            overtimeSec = OVERTIME_SEC,
        ),
    )

    /** DECK zh with the non-blocking resume prompt at remembered page 5 (0-based). */
    fun resumeZh(): SlideState = deckZh().copy(
        currentIndex = 0,
        pageStates = mapOf(
            0 to PageLoad.Ready(
                token = FixturePageToken(index = 0, widthPx = PAGE_WIDTH_PX, heightPx = PAGE_HEIGHT_PX),
                widthPx = PAGE_WIDTH_PX,
                heightPx = PAGE_HEIGHT_PX,
            ),
        ),
        resumePromptPage = RESUME_PAGE,
        timer = TimerSnapshot(pageIndex = 0, accumulatedMs = 42_000L, running = true, overtimeSec = 0L),
    )

    /** DECK zh with the current page Failed and the page_render_failed banner. */
    fun errorZh(): SlideState = deckZh().copy(
        pageStates = mapOf(CURRENT_INDEX to PageLoad.Failed),
        banner = StatusBanner(
            key = KEY_PAGE_RENDER_FAILED,
            params = mapOf("n" to CURRENT_INDEX + 1),
            epoch = 1L,
        ),
    )

    /** Token carried by fixture Ready states; the provider turns it into pixels. */
    data class FixturePageToken(
        val index: Int,
        val widthPx: Int,
        val heightPx: Int,
        val thumb: Boolean = false,
    )

    /** Deterministic bitmap provider for screenshot trees. */
    class FixturePageImageProvider : PageImageProvider {
        private val bitmaps = HashMap<FixturePageToken, ImageBitmap>()

        override fun bitmapFor(token: Any?): ImageBitmap? {
            val fixture = token as? FixturePageToken ?: return null
            return bitmaps.getOrPut(fixture) {
                renderSlideBitmap(fixture).asImageBitmap()
            }
        }
    }

    /** Build a deterministic slide-like ARGB bitmap with bands/lines via setPixels. */
    private fun renderSlideBitmap(token: FixturePageToken): Bitmap {
        val w = token.widthPx
        val h = token.heightPx
        val pixels = IntArray(w * h)
        val white = 0xFFFFFFFF.toInt()
        val brandInk = 0xFF0B534D.toInt()
        val cyan = 0xFF12B5AC.toInt()
        val lineGray = 0xFFB7C2BF.toInt()
        val subGray = 0xFF9AA8A5.toInt()

        fun setRect(x0: Int, y0: Int, x1: Int, y1: Int, color: Int) {
            val xa = x0.coerceIn(0, w)
            val xb = x1.coerceIn(0, w)
            val ya = y0.coerceIn(0, h)
            val yb = y1.coerceIn(0, h)
            for (y in ya until yb) {
                val row = y * w
                for (x in xa until xb) pixels[row + x] = color
            }
        }

        // White paper base.
        for (i in pixels.indices) pixels[i] = white
        // Title band (deep brand ink).
        setRect((w * 0.08f).toInt(), (h * 0.10f).toInt(), (w * 0.58f).toInt(), (h * 0.17f).toInt(), brandInk)
        // Subtitle line.
        setRect((w * 0.08f).toInt(), (h * 0.21f).toInt(), (w * 0.72f).toInt(), (h * 0.235f).toInt(), subGray)
        // Body lines with staggered lengths.
        for (i in 0..6) {
            val y = (h * (0.32f + i * 0.072f)).toInt()
            val endFraction = 0.86f - (i % 3) * 0.13f
            setRect((w * 0.08f).toInt(), y, (w * endFraction).toInt(), y + (h * 0.018f).toInt(), lineGray)
        }
        // Accent block (laser cyan) bottom-left.
        setRect((w * 0.08f).toInt(), (h * 0.80f).toInt(), (w * 0.30f).toInt(), (h * 0.90f).toInt(), cyan)
        // Page-number chip bottom-right (brand ink).
        setRect((w * 0.88f).toInt(), (h * 0.90f).toInt(), (w * 0.93f).toInt(), (h * 0.945f).toInt(), brandInk)

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    private const val PAGE_WIDTH_PX: Int = 1280
    private const val PAGE_HEIGHT_PX: Int = 720
    private const val OVERTIME_MS: Long = 125_000L
    private const val OVERTIME_SEC: Long = 65L
}
