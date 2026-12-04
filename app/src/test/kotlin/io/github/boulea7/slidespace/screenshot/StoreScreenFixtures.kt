package io.github.boulea7.slidespace.screenshot

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.boulea7.slidespace.app.ConfirmRequest
import io.github.boulea7.slidespace.app.DeckSummary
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
import io.github.boulea7.slidespace.sample.SampleDeckContent
import io.github.boulea7.slidespace.sample.SampleSlideArtRenderer
import io.github.boulea7.slidespace.ui.audience.PageImageProvider
import io.github.boulea7.slidespace.ui.components.KEY_PAGE_RENDER_FAILED

/**
 * Deterministic fixture states + a synthetic [PageImageProvider] for the WP7
 * Roborazzi leaf frames. PdfRenderer/PdfDocument cannot run on the plain JVM
 * (hard rule 4), so the deck frames feed [PageLoad.Ready] tokens backed by
 * bitmaps rendered with the SAME [SampleSlideArtRenderer] that paints the
 * shipped sample PDF: the fixed 960x540 coordinate space is scaled onto the
 * token ARGB bitmap through a [Canvas] scale. Every judge-facing store frame
 * therefore shows the locked 11-page bilingual original sample art (real
 * titles, bullets and diagrams), never a synthetic gray setPixels bar; the
 * real SlideCanvas / Compose tree is what the screenshot tests compose and
 * Roborazzi rasterizes.
 */
object StoreScreenFixtures {

    const val AUDIENCE_QUALIFIERS: String = "w1280dp-h720dp-xhdpi"
    const val AUDIENCE_WIDTH_PX: Int = 1280 * 2
    const val AUDIENCE_HEIGHT_PX: Int = 720 * 2

    /** Locked sample deck page count (11, aligned with [SampleDeckContent]). */
    const val DECK_PAGE_COUNT: Int = SampleDeckContent.PAGE_COUNT
    const val CURRENT_INDEX: Int = 3
    const val RESUME_PAGE: Int = 5
    const val IMPORT_DONE: Int = 3
    const val IMPORT_TOTAL: Int = SampleDeckContent.PAGE_COUNT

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

    // ---- S13 recent-deck library shelf fixtures -----------------------
    // Relative timestamps are anchored to the JVM clock at fixture class
    // load; the shelf formats them into the stable 6-minute / 3-hour /
    // 2-day buckets (a few ms of composition drift cannot cross a bucket).
    private val libraryNowMs: Long = System.currentTimeMillis()

    /** Delete target hash: the 24-page review PDF row. */
    const val LIBRARY_REVIEW_DECK_ID: String = "lib-pdf-review-v3-2f9c4a7e1b6d"

    /**
     * HOME zh with three library decks in last-opened order: the code
     * sample (11 pages, 6 minutes ago), the review PDF (24 pages, 3 hours
     * ago — the DeleteDeck confirm target) and the Q4 roadshow PDF
     * (18 pages, 2 days ago). The first-run guide bar is dismissed so all
     * three shelf rows fit the frozen 720dp audience frame unclipped.
     */
    fun homeWithLibraryZh(): SlideState = homeZh().copy(
        settings = SlideSettings(language = AppLanguage.ZH, guideBarDismissed = true),
        decks = listOf(
            DeckSummary(
                id = "lib-sample-10min-8c1d",
                kind = DeckKind.SAMPLE,
                sourceName = "10 分钟学会空间课件",
                sizeBytes = 1_842_000L,
                pageCount = DECK_PAGE_COUNT,
                importedAtEpochMs = libraryNowMs - 2L * DAY_MS,
                lastOpenedAtEpochMs = libraryNowMs - 6L * MINUTE_MS,
                uriKind = UriKind.ASSET_SAMPLE,
            ),
            DeckSummary(
                id = LIBRARY_REVIEW_DECK_ID,
                kind = DeckKind.PDF,
                sourceName = "空间课件评审稿-v3.pdf",
                sizeBytes = 8_420_000L,
                pageCount = 24,
                importedAtEpochMs = libraryNowMs - 5L * DAY_MS,
                lastOpenedAtEpochMs = libraryNowMs - 3L * HOUR_MS,
                uriKind = UriKind.SAF_DOC,
            ),
            DeckSummary(
                id = "lib-pdf-q4-roadshow-5e7f",
                kind = DeckKind.PDF,
                sourceName = "Q4 产品路演.pdf",
                sizeBytes = 12_900_000L,
                pageCount = 18,
                importedAtEpochMs = libraryNowMs - 20L * DAY_MS,
                lastOpenedAtEpochMs = libraryNowMs - 2L * DAY_MS,
                uriKind = UriKind.SAF_DOC,
            ),
        ),
    )

    /** HOME en with the same three decks and English source names. */
    fun homeWithLibraryEn(): SlideState = homeEn().copy(
        settings = SlideSettings(language = AppLanguage.EN, guideBarDismissed = true),
        decks = listOf(
            DeckSummary(
                id = "lib-sample-10min-8c1d",
                kind = DeckKind.SAMPLE,
                sourceName = "10-Minute Spatial Slides",
                sizeBytes = 1_842_000L,
                pageCount = DECK_PAGE_COUNT,
                importedAtEpochMs = libraryNowMs - 2L * DAY_MS,
                lastOpenedAtEpochMs = libraryNowMs - 6L * MINUTE_MS,
                uriKind = UriKind.ASSET_SAMPLE,
            ),
            DeckSummary(
                id = LIBRARY_REVIEW_DECK_ID,
                kind = DeckKind.PDF,
                sourceName = "Spatial Deck Review v3.pdf",
                sizeBytes = 8_420_000L,
                pageCount = 24,
                importedAtEpochMs = libraryNowMs - 5L * DAY_MS,
                lastOpenedAtEpochMs = libraryNowMs - 3L * HOUR_MS,
                uriKind = UriKind.SAF_DOC,
            ),
            DeckSummary(
                id = "lib-pdf-q4-roadshow-5e7f",
                kind = DeckKind.PDF,
                sourceName = "Q4 Product Roadshow.pdf",
                sizeBytes = 12_900_000L,
                pageCount = 18,
                importedAtEpochMs = libraryNowMs - 20L * DAY_MS,
                lastOpenedAtEpochMs = libraryNowMs - 2L * DAY_MS,
                uriKind = UriKind.SAF_DOC,
            ),
        ),
    )

    /** Library zh with the global DeleteDeck confirm for the review PDF. */
    fun deleteDeckConfirmZh(): SlideState = homeWithLibraryZh().copy(
        confirm = ConfirmRequest.DeleteDeck(LIBRARY_REVIEW_DECK_ID),
    )

    /** HOME importing: ImportBar at 3/11. */
    fun homeImportZh(): SlideState = homeZh().copy(
        phase = io.github.boulea7.slidespace.app.Phase.IMPORTING,
        importProgress = ImportProgress(done = IMPORT_DONE, total = IMPORT_TOTAL),
    )

    /** DECK zh: 11 pages, current index 3 (page 4, WINDOW_TOPOLOGY) Ready, overtime timer. */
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

    /**
     * Render the locked bilingual sample page [FixturePageToken.index] with the
     * shared [SampleSlideArtRenderer] into a deterministic ARGB bitmap. The
     * renderer paints in its fixed 960x540 coordinate space; the bitmap
     * [Canvas] scales that space to the token pixel size (the exact token
     * aspect is used, including the 720x406 thumbnail tiles). This is the same
     * painter that produces the shipped sample PDF, so store frames show the
     * real SampleDeckContent titles, bullets and diagrams.
     */
    private fun renderSlideBitmap(token: FixturePageToken): Bitmap {
        val bitmap = Bitmap.createBitmap(token.widthPx, token.heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(
            token.widthPx / SampleDeckContent.PAGE_WIDTH_PT.toFloat(),
            token.heightPx / SampleDeckContent.PAGE_HEIGHT_PT.toFloat(),
        )
        SampleSlideArtRenderer.drawPage(
            canvas,
            SampleDeckContent.pages[token.index],
        )
        return bitmap
    }

    private const val PAGE_WIDTH_PX: Int = 1280
    private const val PAGE_HEIGHT_PX: Int = 720
    private const val OVERTIME_MS: Long = 125_000L
    private const val OVERTIME_SEC: Long = 65L

    private const val MINUTE_MS: Long = 60_000L
    private const val HOUR_MS: Long = 60L * MINUTE_MS
    private const val DAY_MS: Long = 24L * HOUR_MS
}
