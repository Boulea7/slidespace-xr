package io.github.boulea7.slidespace.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import java.io.File

/**
 * Shared Roborazzi capture + pixel gate for the WP7/WP8 leaf frames. Every
 * screenshot test writes its PNG under `store.screens.dir` (the
 * `recordStoreScreens` task points it at `store/screens`; plain
 * `testDebugUnitTest` keeps `app/build/store-screens`) and asserts presence,
 * byte size, exact frame dimensions, luminance variance (non-blank) and a
 * negligible near-black fraction (the pure-white liquid-glass rule) via
 * [PngProbe].
 */
object ScreenshotCapture {

    const val MIN_LUMINANCE_VARIANCE: Double = 120.0
    const val MAX_NEAR_BLACK_FRACTION: Double = 0.01

    fun capture(
        fileName: String,
        expectedWidthPx: Int,
        expectedHeightPx: Int,
        content: @Composable () -> Unit,
    ) {
        val dir = File(System.getProperty("store.screens.dir") ?: "build/store-screens")
        dir.mkdirs()
        val out = File(dir, fileName)
        captureRoboImage(out.absolutePath) {
            Box(modifier = Modifier.fillMaxSize()) { content() }
        }

        assertTrue("screenshot was not written: ${out.absolutePath}", out.exists())
        assertTrue("screenshot too small: ${out.length()} bytes", out.length() > 20_000L)

        val stats = PngProbe.stats(out)
        assertTrue(
            "unexpected size for $fileName: ${stats.width}x${stats.height}, expected " +
                "${expectedWidthPx}x${expectedHeightPx}",
            stats.width == expectedWidthPx && stats.height == expectedHeightPx,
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
            "SLIDESPACE_SCREEN $fileName ${stats.width}x${stats.height} ${out.length()}B " +
                "var=${"%.1f".format(stats.varianceLuma)} nearBlack=${"%.4f".format(stats.nearBlackFraction)} " +
                "-> ${out.absolutePath}",
        )
    }
}
