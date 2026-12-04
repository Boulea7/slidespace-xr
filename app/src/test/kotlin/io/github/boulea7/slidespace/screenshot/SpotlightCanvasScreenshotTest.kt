package io.github.boulea7.slidespace.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import io.github.boulea7.slidespace.domain.NormalizedPoint
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.audience.SpotlightCanvas
import java.io.File

/**
 * WP9 spotlight canvas pixel gate (SPEC §11.2 / acceptance #8): renders the
 * REAL plain [SpotlightCanvas] leaf over a deterministic slide-like page
 * (white paper, grey body lines, deep-teal title block) at
 * `w1280dp-h720dp-xhdpi` (2560x1440 px) for the two frozen radius settings
 * rho = 0.14 (default) and rho = 0.25 (max).
 *
 * Assertions via [PngProbe]:
 * - exact frame dimensions and a written PNG;
 * - the circle interior (centre block) is brighter than the outside white
 *   sample strips, proving the EvenOdd `#8CF4F6FA` neutral-white glass dims
 *   the outside rather than leaving it identical;
 * - the whole frame has NO pure-black pixel: the minimum R/G/B channel across
 *   every pixel is strictly positive (the veil is light glass, never a black
 *   mask; the deep-teal fixture block stays far from black too).
 *
 * Frames are written as `real-spotlight-r014.png` / `real-spotlight-r025.png`
 * under `store.screens.dir` and opened for visual inspection.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = StoreScreenFixtures.AUDIENCE_QUALIFIERS, application = Application::class)
class SpotlightCanvasScreenshotTest {

    @Test
    fun spotlightDimmsOutsideWithNeutralGlassAndNeverPureBlack() {
        for (rho in listOf(0.14, 0.25)) {
            val tag = if (rho < 0.2) "r014" else "r025"
            val fileName = "real-spotlight-$tag.png"
            captureSpotlightFrame(fileName) {
                SpotlightTestPage {
                    SpotlightCanvas(
                        center = NormalizedPoint.CENTER,
                        radiusFraction = rho,
                    )
                }
            }

            val png = File(screensDir(), fileName)
            assertTrue("spotlight frame not written: ${png.absolutePath}", png.exists())
            val image = PngProbe.decodeArgb(png)
            assertTrue(
                "$fileName size ${image.width}x${image.height} != " +
                    "${StoreScreenFixtures.AUDIENCE_WIDTH_PX}x${StoreScreenFixtures.AUDIENCE_HEIGHT_PX}",
                image.width == StoreScreenFixtures.AUDIENCE_WIDTH_PX &&
                    image.height == StoreScreenFixtures.AUDIENCE_HEIGHT_PX,
            )

            val w = image.width
            val h = image.height
            val cx = w / 2
            val cy = h / 2
            val radiusPx = (rho * w).toInt()

            // Interior brightness: small block at the circle centre (white page).
            val insideLuma = averageLuma(image, cx - INSIDE_HALF, cy - INSIDE_HALF, cx + INSIDE_HALF, cy + INSIDE_HALF)

            // Outside brightness: four mid-edge strips over the white paper,
            // all well beyond the largest radius (rho=.25 -> 640px).
            val outsideLuma = listOf(
                averageLuma(image, cx - SAMPLE_HALF, EDGE_TOP - SAMPLE_HALF, cx + SAMPLE_HALF, EDGE_TOP + SAMPLE_HALF),
                averageLuma(image, cx - SAMPLE_HALF, h - EDGE_TOP - SAMPLE_HALF, cx + SAMPLE_HALF, h - EDGE_TOP + SAMPLE_HALF),
                averageLuma(image, EDGE_LEFT - SAMPLE_HALF, cy - SAMPLE_HALF, EDGE_LEFT + SAMPLE_HALF, cy + SAMPLE_HALF),
                averageLuma(image, w - EDGE_LEFT - SAMPLE_HALF, cy - SAMPLE_HALF, w - EDGE_LEFT + SAMPLE_HALF, cy + SAMPLE_HALF),
            ).average()

            assertTrue(
                "$fileName: circle centre luma=$insideLuma must be brighter than " +
                    "outside veil luma=$outsideLuma (radiusPx=$radiusPx)",
                insideLuma > outsideLuma + DIM_MIN_LUMA_DELTA,
            )

            // Hard visual rule: no pure-black pixel anywhere (min channel > 0).
            val minChannel = image.minChannel()
            assertTrue(
                "$fileName contains a pure-black channel (minChannel=$minChannel); " +
                    "spotlight dimming must be neutral white glass only",
                minChannel > 0,
            )

            // The outside veil must carry the cool neutral tint (R slightly below
            // G/B and all channels high), not a dark mask.
            val outsidePixel = image.pixel(cx, EDGE_TOP)
            assertTrue(
                "$fileName outside pixel rgb=(${PngProbe.red(outsidePixel)}," +
                    "${PngProbe.green(outsidePixel)},${PngProbe.blue(outsidePixel)}) " +
                    "should be light neutral glass",
                PngProbe.red(outsidePixel) > 220 &&
                    PngProbe.green(outsidePixel) > 225 &&
                    PngProbe.blue(outsidePixel) > 228,
            )

            println(
                "SPOTLIGHT_PIXEL $fileName rho=$rho rPx=$radiusPx insideLuma=" +
                    "%.2f".format(insideLuma) + " outsideLuma=%.2f".format(outsideLuma) +
                    " minChannel=$minChannel",
            )
        }
    }

    /** Deterministic slide-like page behind the spotlight: white paper + blocks. */
    @Composable
    private fun SpotlightTestPage(content: @Composable () -> Unit) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SlideTokens.CanvasPaper),
        ) {
            // Deep-teal title block (kept outside the mid-edge sample strips and
            // outside both circles at the bottom-right).
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 120.dp, bottom = 120.dp)
                    .width(420.dp)
                    .height(120.dp)
                    .background(SlideTokens.BrandInk),
            )
            // Grey body lines on the left.
            repeat(5) { index ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 90.dp, top = (180 + index * 90).dp)
                        .width((520 - index * 46).dp)
                        .height(18.dp)
                        .background(SlideTokens.HairlineStrong.copy(alpha = 0.55f)),
                )
            }
            content()
        }
    }

    private fun captureSpotlightFrame(fileName: String, content: @Composable () -> Unit) {
        val dir = screensDir()
        dir.mkdirs()
        val out = File(dir, fileName)
        captureRoboImage(out.absolutePath) {
            Box(modifier = Modifier.fillMaxSize()) { content() }
        }
        assertTrue("screenshot was not written: ${out.absolutePath}", out.exists())
        assertTrue("screenshot too small: ${out.length()} bytes", out.length() > 20_000L)
    }

    private fun screensDir(): File =
        File(System.getProperty("store.screens.dir") ?: "build/store-screens")

    private fun averageLuma(image: PngProbe.ArgbImage, x0: Int, y0: Int, x1: Int, y1: Int): Double {
        val xa = x0.coerceIn(0, image.width - 1)
        val xb = x1.coerceIn(0, image.width - 1)
        val ya = y0.coerceIn(0, image.height - 1)
        val yb = y1.coerceIn(0, image.height - 1)
        var sum = 0.0
        var count = 0
        for (y in ya..yb) {
            for (x in xa..xb) {
                sum += image.luma(image.pixel(x, y))
                count++
            }
        }
        return if (count == 0) 0.0 else sum / count
    }

    private companion object {
        const val INSIDE_HALF: Int = 20
        const val SAMPLE_HALF: Int = 6
        const val EDGE_TOP: Int = 24
        const val EDGE_LEFT: Int = 24
        const val DIM_MIN_LUMA_DELTA: Double = 1.5
    }
}
