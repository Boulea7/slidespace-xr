package io.github.boulea7.slidespace.screenshot

import android.app.Application
import androidx.compose.ui.graphics.asAndroidBitmap
import io.github.boulea7.slidespace.sample.SampleDeckContent
import io.github.boulea7.slidespace.sample.SampleDiagram
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.FileOutputStream

/**
 * Contract for the store-frame real-sample-art migration (chunk1 spec A):
 *
 *  - every one of the locked [SampleDeckContent.PAGE_COUNT] bilingual pages is
 *    rendered through the real [StoreScreenFixtures.FixturePageImageProvider]
 *    (which paints via `SampleSlideArtRenderer`, the same 960x540 painter as
 *    the sample PDF) into a token-sized ARGB bitmap;
 *  - each rasterised page is written to a temporary PNG and probed with the
 *    dependency-free [PngProbe]: it must carry strong luminance variance
 *    (real typography/diagrams, not a flat gray bar) and a negligible
 *    near-black fraction (the design's darkest fills are deep brand teal
 *    `#0B534D`, Rec.601 luma well above the 24 threshold);
 *  - both screenshot fixture page counts are locked to
 *    [SampleDeckContent.PAGE_COUNT] and every fixture-used index is in range;
 *  - the audience current token stays on page index 3 = WINDOW_TOPOLOGY
 *    (store frame "第 4/11 页"), while the presenter current token is the
 *    NOTES_TIMER page (index 5 / page 6) that matches the W2 notes+timer
 *    chrome.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SampleSlideFixtureArtTest {

    @get:Rule
    val tempFolder: TemporaryFolder = TemporaryFolder()

    @Test
    fun allElevenLockedPagesRenderThroughFixtureProviderWithPixelGates() {
        val provider = StoreScreenFixtures.FixturePageImageProvider()
        assertEquals(SampleDeckContent.PAGE_COUNT, SampleDeckContent.pages.size)

        for (index in SampleDeckContent.pages.indices) {
            val token = StoreScreenFixtures.FixturePageToken(
                index = index,
                widthPx = FULL_PAGE_W,
                heightPx = FULL_PAGE_H,
            )
            val imageBitmap = provider.bitmapFor(token)
            assertNotNull("page $index provider returned null", imageBitmap)
            val bitmap = requireNotNull(imageBitmap).asAndroidBitmap()
            assertEquals("page $index bitmap width", FULL_PAGE_W, bitmap.width)
            assertEquals("page $index bitmap height", FULL_PAGE_H, bitmap.height)

            val png = tempFolder.newFile("sample-page-$index.png")
            FileOutputStream(png).use { output ->
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)
            }

            val stats = PngProbe.stats(png, sampleStep = 4, nearBlackLuma = 24.0)
            assertEquals("page $index PNG width", FULL_PAGE_W, stats.width)
            assertEquals("page $index PNG height", FULL_PAGE_H, stats.height)
            assertTrue(
                "page $index looks like a flat gray bar (variance=${stats.varianceLuma}, " +
                    "mean=${stats.meanLuma})",
                stats.varianceLuma > MIN_VARIANCE,
            )
            assertTrue(
                "page $index has too many near-black pixels (fraction=${stats.nearBlackFraction})",
                stats.nearBlackFraction < MAX_NEAR_BLACK_FRACTION,
            )
        }
    }

    @Test
    fun fixturePageCountsMatchLockedSampleDeckAndUsedIndicesAreInRange() {
        assertEquals(SampleDeckContent.PAGE_COUNT, StoreScreenFixtures.DECK_PAGE_COUNT)
        assertEquals(SampleDeckContent.PAGE_COUNT, PresenterScreenFixtures.PAGE_COUNT)
        assertEquals(SampleDeckContent.PAGE_COUNT, StoreScreenFixtures.IMPORT_TOTAL)
        assertTrue(StoreScreenFixtures.IMPORT_DONE <= StoreScreenFixtures.IMPORT_TOTAL)

        val usedIndices = listOf(
            StoreScreenFixtures.CURRENT_INDEX,
            StoreScreenFixtures.RESUME_PAGE,
            PresenterScreenFixtures.CURRENT_INDEX,
        )
        for (index in usedIndices) {
            assertTrue("fixture index $index is negative", index >= 0)
            assertTrue(
                "fixture index $index is outside the locked ${SampleDeckContent.PAGE_COUNT} pages",
                index < SampleDeckContent.PAGE_COUNT,
            )
        }
    }

    @Test
    fun audienceAndPresenterCurrentTokensCarryTheExpectedDiagrams() {
        val audiencePage = SampleDeckContent.pages[StoreScreenFixtures.CURRENT_INDEX]
        assertEquals(SampleDiagram.WINDOW_TOPOLOGY, audiencePage.diagram)
        assertEquals(3, StoreScreenFixtures.CURRENT_INDEX)

        val presenterPage = SampleDeckContent.pages[PresenterScreenFixtures.CURRENT_INDEX]
        assertEquals(SampleDiagram.NOTES_TIMER, presenterPage.diagram)
        assertEquals(5, PresenterScreenFixtures.CURRENT_INDEX)
    }

    private companion object {
        const val FULL_PAGE_W = 1280
        const val FULL_PAGE_H = 720
        const val MIN_VARIANCE = 60.0
        const val MAX_NEAR_BLACK_FRACTION = 0.02
    }
}
