package io.github.boulea7.slidespace.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import io.github.boulea7.slidespace.domain.NormalizedPoint
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.audience.LaserCanvas
import java.io.File
import kotlin.math.abs

/**
 * WP9 laser canvas pixel gate (SPEC §11.2 / acceptance #8): renders the REAL
 * plain [LaserCanvas] leaf tree under Robolectric + Roborazzi at
 * `w360dp-h360dp-xhdpi` (720x720 px) for the centre and all four corners and
 * for each of the three frozen laser token colours (brand teal #12B5AC, warm
 * red #D24B5E, amber #B97E1F) — 15 frames.
 *
 * Every frame is decoded with the dependency-free [PngProbe] and the pixels
 * around the mapped point are sampled: the 2 dp solid core (full intensity,
 * `active = true`) must hit the exact token colour, including at the clipped
 * corner positions. The PNGs are written to `store.screens.dir`
 * (`store/screens` for recordStoreScreens, `app/build/store-screens` for the
 * plain unit-test task) as `real-laser-*.png` and are opened for visual
 * inspection.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = LaserCanvasScreenshotTest.QUALIFIERS, application = Application::class)
class LaserCanvasScreenshotTest {

    @Test
    fun laserDotHitsTokenColourAtCentreAndCornersForAllThreeColours() {
        for (position in POSITIONS) {
            for (colour in COLOURS) {
                val fileName = "real-laser-${position.name}-${colour.name}.png"
                captureLaserFrame(fileName) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SlideTokens.CanvasPaper),
                    ) {
                        LaserCanvas(
                            point = position.point,
                            colorArgb = colour.argb,
                            active = true,
                        )
                    }
                }

                val png = File(screensDir(), fileName)
                assertTrue("laser frame not written: ${png.absolutePath}", png.exists())
                val image = PngProbe.decodeArgb(png)
                assertTrue(
                    "$fileName size ${image.width}x${image.height} != ${WIDTH_PX}x${HEIGHT_PX}",
                    image.width == WIDTH_PX && image.height == HEIGHT_PX,
                )

                val centreX = (position.point.x * WIDTH_PX).toInt().coerceIn(0, WIDTH_PX - 1)
                val centreY = (position.point.y * HEIGHT_PX).toInt().coerceIn(0, HEIGHT_PX - 1)

                // The mapped centre pixel must be the solid token core.
                val centrePixel = image.pixel(centreX, centreY)
                assertColourClose(
                    fileName = fileName,
                    label = "centre($centreX,$centreY)",
                    actual = centrePixel,
                    expectedRgb = colour.rgb,
                    tolerance = CENTRE_TOLERANCE,
                )

                // A small window around the point must contain a cluster of
                // core pixels matching the token colour (corner dots are clipped).
                var matches = 0
                for (y in (centreY - SEARCH_RADIUS)..(centreY + SEARCH_RADIUS)) {
                    for (x in (centreX - SEARCH_RADIUS)..(centreX + SEARCH_RADIUS)) {
                        if (x !in 0 until image.width || y !in 0 until image.height) continue
                        val p = image.pixel(x, y)
                        if (channelDistance(p, colour.rgb) <= CORE_TOLERANCE) matches++
                    }
                }
                assertTrue(
                    "$fileName: expected a solid ${colour.name} core cluster near " +
                        "($centreX,$centreY), only $matches matching pixels",
                    matches >= MIN_CORE_PIXELS,
                )
                println(
                    "LASER_PIXEL $fileName centre=($centreX,$centreY) coreMatches=$matches " +
                        "centreRgb=${image.red(centrePixel)},${image.green(centrePixel)}," +
                        "${image.blue(centrePixel)}",
                )
            }
        }
    }

    private fun captureLaserFrame(fileName: String, content: @Composable () -> Unit) {
        val dir = screensDir()
        dir.mkdirs()
        val out = File(dir, fileName)
        captureRoboImage(out.absolutePath) {
            Box(modifier = Modifier.fillMaxSize()) { content() }
        }
        assertTrue("screenshot was not written: ${out.absolutePath}", out.exists())
        assertTrue("screenshot too small: ${out.length()} bytes", out.length() > 1_000L)
    }

    private fun screensDir(): File =
        File(System.getProperty("store.screens.dir") ?: "build/store-screens")

    private fun assertColourClose(
        fileName: String,
        label: String,
        actual: Int,
        expectedRgb: IntArray,
        tolerance: Int,
    ) {
        val dr = abs(PngProbe.red(actual) - expectedRgb[0])
        val dg = abs(PngProbe.green(actual) - expectedRgb[1])
        val db = abs(PngProbe.blue(actual) - expectedRgb[2])
        assertTrue(
            "$fileName $label pixel rgb=(${PngProbe.red(actual)}," +
                "${PngProbe.green(actual)},${PngProbe.blue(actual)}) not close to token " +
                "rgb=(${expectedRgb[0]},${expectedRgb[1]},${expectedRgb[2]}) " +
                "(deltas $dr,$dg,$db, tol=$tolerance)",
            dr <= tolerance && dg <= tolerance && db <= tolerance,
        )
    }

    private fun channelDistance(pixel: Int, expectedRgb: IntArray): Int = maxOf(
        abs(PngProbe.red(pixel) - expectedRgb[0]),
        abs(PngProbe.green(pixel) - expectedRgb[1]),
        abs(PngProbe.blue(pixel) - expectedRgb[2]),
    )

    private data class Position(val name: String, val point: NormalizedPoint)

    private data class LaserColour(val name: String, val argb: Long, val rgb: IntArray)

    companion object {
        const val QUALIFIERS: String = "w360dp-h360dp-xhdpi"
        const val WIDTH_PX: Int = 360 * 2
        const val HEIGHT_PX: Int = 360 * 2

        private const val CENTRE_TOLERANCE: Int = 28
        private const val CORE_TOLERANCE: Int = 48
        private const val SEARCH_RADIUS: Int = 16
        private const val MIN_CORE_PIXELS: Int = 6

        private val POSITIONS: List<Position> = listOf(
            Position("center", NormalizedPoint.CENTER),
            Position("topleft", NormalizedPoint(0.0, 0.0)),
            Position("topright", NormalizedPoint(1.0, 0.0)),
            Position("bottomleft", NormalizedPoint(0.0, 1.0)),
            Position("bottomright", NormalizedPoint(1.0, 1.0)),
        )

        private val COLOURS: List<LaserColour> = listOf(
            LaserColour("cyan", 0xFF12B5ACL, intArrayOf(0x12, 0xB5, 0xAC)),
            LaserColour("red", 0xFFD24B5EL, intArrayOf(0xD2, 0x4B, 0x5E)),
            LaserColour("amber", 0xFFB97E1FL, intArrayOf(0xB9, 0x7E, 0x1F)),
        )
    }
}
