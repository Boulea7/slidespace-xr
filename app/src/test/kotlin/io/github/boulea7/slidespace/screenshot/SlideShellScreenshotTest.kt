package io.github.boulea7.slidespace.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.boulea7.slidespace.i18n.EnCopy
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.ui.AudienceShellPlaceholder
import io.github.boulea7.slidespace.ui.PresenterShellPlaceholder
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream

/**
 * WP1 visual gate: renders the REAL plain inner Compose trees of both window
 * shells (never the PICO Spatial containers) on the JVM via Robolectric NATIVE
 * graphics + Roborazzi and writes PNGs to the `store.screens.dir` system
 * property (store/screens for the recordStoreScreens task, app/build/... for
 * plain testDebugUnitTest).
 *
 * Sizes match the frozen window dp at xhdpi (density 2):
 * - Audience MainPlanarWindow 1280x720 dp -> 2560x1440 px
 * - Presenter 1000x760 dp -> 2000x1520 px
 *
 * The produced PNGs are opened and visually inspected (no clipping, no
 * half-cut labels, no overlap, no black borders, no CJK line starting with a
 * closing punctuation).
 */
@RunWith(RobolectricTestRunner::class)
class SlideShellScreenshotTest {

    @Test
    @Config(qualifiers = AUDIENCE_QUALIFIERS, application = Application::class)
    fun audienceShellChinese() {
        captureShellPng(
            fileName = "shell-audience-zh.png",
            expectedWidthPx = AUDIENCE_WIDTH_PX,
            expectedHeightPx = AUDIENCE_HEIGHT_PX,
        ) {
            AudienceShellPlaceholder(copy = ZhCopy)
        }
    }

    @Test
    @Config(qualifiers = AUDIENCE_QUALIFIERS, application = Application::class)
    fun audienceShellEnglish() {
        captureShellPng(
            fileName = "shell-audience-en.png",
            expectedWidthPx = AUDIENCE_WIDTH_PX,
            expectedHeightPx = AUDIENCE_HEIGHT_PX,
        ) {
            AudienceShellPlaceholder(copy = EnCopy)
        }
    }

    @Test
    @Config(qualifiers = PRESENTER_QUALIFIERS, application = Application::class)
    fun presenterShellChinese() {
        captureShellPng(
            fileName = "shell-presenter-zh.png",
            expectedWidthPx = PRESENTER_WIDTH_PX,
            expectedHeightPx = PRESENTER_HEIGHT_PX,
        ) {
            PresenterShellPlaceholder(copy = ZhCopy)
        }
    }

    @Test
    @Config(qualifiers = PRESENTER_QUALIFIERS, application = Application::class)
    fun presenterShellEnglish() {
        captureShellPng(
            fileName = "shell-presenter-en.png",
            expectedWidthPx = PRESENTER_WIDTH_PX,
            expectedHeightPx = PRESENTER_HEIGHT_PX,
        ) {
            PresenterShellPlaceholder(copy = EnCopy)
        }
    }

    private fun captureShellPng(
        fileName: String,
        expectedWidthPx: Int,
        expectedHeightPx: Int,
        content: @Composable () -> Unit,
    ) {
        val dir = File(System.getProperty("store.screens.dir") ?: "build/store-screens")
        dir.mkdirs()
        val out = File(dir, fileName)
        // roborazzi.test.record=true is set by the Gradle Test tasks; without
        // it captureRoboImage silently no-ops.
        captureRoboImage(out.absolutePath) {
            androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        }

        assertTrue("screenshot was not written: ${out.absolutePath}", out.exists())
        assertTrue(
            "screenshot too small: ${out.absolutePath} (${out.length()} bytes)",
            out.length() > 20_000L,
        )
        val (width, height) = readPngDimensions(out)
        assertTrue("screenshot has no decodable dimensions: ${out.absolutePath}", width > 0 && height > 0)
        assertTrue(
            "unexpected size for $fileName: ${width}x$height, expected " +
                "${expectedWidthPx}x${expectedHeightPx} (dp x xhdpi density 2)",
            width == expectedWidthPx && height == expectedHeightPx,
        )
        println("SHELL_SCREEN $fileName ${width}x${height} ${out.length()}B -> ${out.absolutePath}")
    }

    /** Parses PNG IHDR width/height (big-endian uint32 at bytes 16..23). */
    private fun readPngDimensions(png: File): Pair<Int, Int> {
        DataInputStream(FileInputStream(png)).use { input ->
            val signature = ByteArray(8)
            input.readFully(signature)
            check(
                signature.contentEquals(
                    byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
                ),
            ) { "not a PNG: ${png.absolutePath}" }
            input.readInt() // IHDR chunk length
            val type = ByteArray(4)
            input.readFully(type)
            check(type.contentEquals("IHDR".toByteArray())) { "missing IHDR: ${png.absolutePath}" }
            val width = input.readInt()
            val height = input.readInt()
            return width to height
        }
    }

    companion object {
        private const val AUDIENCE_QUALIFIERS = "w1280dp-h720dp-xhdpi"
        private const val PRESENTER_QUALIFIERS = "w1000dp-h760dp-xhdpi"
        private const val AUDIENCE_WIDTH_PX = 1280 * 2
        private const val AUDIENCE_HEIGHT_PX = 720 * 2
        private const val PRESENTER_WIDTH_PX = 1000 * 2
        private const val PRESENTER_HEIGHT_PX = 760 * 2
    }
}
