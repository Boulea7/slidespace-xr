package io.github.boulea7.slidespace.screenshot

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.boulea7.slidespace.i18n.EnCopy
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.ui.audience.AudienceScreenContent
import io.github.boulea7.slidespace.ui.audience.StorageErrorScreen
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * WP7 visual gate: renders the REAL plain inner W1 Audience tree
 * ([AudienceScreenContent], never the Spatial container) under Robolectric
 * graphics + Roborazzi at the frozen 1280x720dp xhdpi frame (2560x1440 px).
 *
 * Frames:
 *  - real-audience-home-zh / -en: HOME top bar (brand + language target name +
 *    gear + presenter), primary PDF CTA, original-sample hero card, guide bar;
 *  - real-audience-deck-zh: 11-page locked sample deck at page 4 Ready with
 *    the real SampleSlideArtRenderer page bitmap, 16:9 white canvas, side hot
 *    zones and the bottom capsule (overtime timer in the overtime colour);
 *  - real-audience-resume-zh: non-blocking ResumeCard at remembered page 6;
 *  - real-audience-error-zh: current-page failed placeholder + page_render_failed
 *    banner;
 *  - real-audience-import-zh: ImportBar 3/11;
 *  - real-audience-storage-error-zh: full-screen storage error card + retry.
 *
 * Every PNG is opened and visually inspected by the implementing agent (no
 * clipping / half-cut labels / overlap / black borders / CJK line starting with
 * closing punctuation). The test asserts file presence/size, exact dimensions,
 * pixel variance (non-blank) and a negligible near-black fraction (the white
 * liquid-glass rule) via the dependency-free [PngProbe].
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = StoreScreenFixtures.AUDIENCE_QUALIFIERS, application = Application::class)
class AudienceLeafScreenshotTest {

    @Test
    fun realAudienceHomeChinese() {
        captureAudiencePng("real-audience-home-zh.png") {
            AudienceScreenContent(
                state = StoreScreenFixtures.homeZh(),
                copy = ZhCopy,
                onDispatch = {},
                picker = null,
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
            )
        }
    }

    @Test
    fun realAudienceHomeEnglish() {
        captureAudiencePng("real-audience-home-en.png") {
            AudienceScreenContent(
                state = StoreScreenFixtures.homeEn(),
                copy = EnCopy,
                onDispatch = {},
                picker = null,
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
            )
        }
    }

    @Test
    fun realAudienceDeckChinese() {
        captureAudiencePng("real-audience-deck-zh.png") {
            AudienceScreenContent(
                state = StoreScreenFixtures.deckZh(),
                copy = ZhCopy,
                onDispatch = {},
                picker = null,
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
            )
        }
    }

    @Test
    fun realAudienceResumeChinese() {
        captureAudiencePng("real-audience-resume-zh.png") {
            AudienceScreenContent(
                state = StoreScreenFixtures.resumeZh(),
                copy = ZhCopy,
                onDispatch = {},
                picker = null,
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
            )
        }
    }

    @Test
    fun realAudienceErrorChinese() {
        captureAudiencePng("real-audience-error-zh.png") {
            AudienceScreenContent(
                state = StoreScreenFixtures.errorZh(),
                copy = ZhCopy,
                onDispatch = {},
                picker = null,
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
            )
        }
    }

    @Test
    fun realAudienceImportChinese() {
        captureAudiencePng("real-audience-import-zh.png") {
            AudienceScreenContent(
                state = StoreScreenFixtures.homeImportZh(),
                copy = ZhCopy,
                onDispatch = {},
                picker = null,
                imageProvider = StoreScreenFixtures.FixturePageImageProvider(),
            )
        }
    }

    @Test
    fun realAudienceStorageErrorChinese() {
        captureAudiencePng("real-audience-storage-error-zh.png") {
            StorageErrorScreen(copy = ZhCopy, onRetry = {})
        }
    }

    private fun captureAudiencePng(fileName: String, content: @Composable () -> Unit) {
        val dir = File(System.getProperty("store.screens.dir") ?: "build/store-screens")
        dir.mkdirs()
        val out = File(dir, fileName)
        // roborazzi.test.record=true is set by the Gradle Test tasks.
        captureRoboImage(out.absolutePath) {
            Box(modifier = Modifier.fillMaxSize()) { content() }
        }

        assertTrue("screenshot was not written: ${out.absolutePath}", out.exists())
        assertTrue("screenshot too small: ${out.length()} bytes", out.length() > 30_000L)

        val stats = PngProbe.stats(out)
        assertTrue(
            "unexpected size for $fileName: ${stats.width}x${stats.height}, expected " +
                "${StoreScreenFixtures.AUDIENCE_WIDTH_PX}x${StoreScreenFixtures.AUDIENCE_HEIGHT_PX}",
            stats.width == StoreScreenFixtures.AUDIENCE_WIDTH_PX &&
                stats.height == StoreScreenFixtures.AUDIENCE_HEIGHT_PX,
        )
        assertTrue(
            "$fileName looks blank (luminance variance=${stats.varianceLuma}, mean=${stats.meanLuma})",
            stats.varianceLuma > MIN_LUMINANCE_VARIANCE,
        )
        assertTrue(
            "$fileName has a near-black border/fill fraction=${stats.nearBlackFraction}",
            stats.nearBlackFraction < MAX_NEAR_BLACK_FRACTION,
        )
        println(
            "AUDIENCE_SCREEN $fileName ${stats.width}x${stats.height} ${out.length()}B " +
                "var=${"%.1f".format(stats.varianceLuma)} nearBlack=${"%.4f".format(stats.nearBlackFraction)} -> ${out.absolutePath}",
        )
    }

    private companion object {
        const val MIN_LUMINANCE_VARIANCE: Double = 120.0
        const val MAX_NEAR_BLACK_FRACTION: Double = 0.01
    }
}
