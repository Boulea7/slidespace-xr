package io.github.boulea7.slidespace.sample

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.MessageDigest

/**
 * Instrumented determinism / render check for [SamplePdfBuilder] (hard rule 4,
 * task WP6). `android.graphics.pdf.PdfDocument` / `PdfRenderer` cannot run on
 * the plain JVM, so the deterministic-build contract lives here as a
 * compile-checked androidTest (run on a PICO Space Pro / API 35 emulator by
 * the device owner; this workflow only compiles the androidTest APK).
 *
 * Locks:
 * - two builds into independent TargetContext temp directories produce
 *   byte-identical PDFs and identical SHA-256 (fixed layout, no timestamps);
 * - the system PdfRenderer reports exactly [SampleDeckContent.PAGE_COUNT]
 *   pages;
 * - rendered pages contain real non-white pixels (the self-drawn diagrams and
 *   bilingual text actually rasterize).
 */
@RunWith(AndroidJUnit4::class)
class SamplePdfBuilderInstrumentedTest {

    @Test
    fun twoBuildsAreByteIdenticalAndHaveExpectedPageCount() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dir1 = File(context.cacheDir, "sample-pdf-determinism-1").apply { mkdirs() }
        val dir2 = File(context.cacheDir, "sample-pdf-determinism-2").apply { mkdirs() }
        val file1 = File(dir1, "sample.pdf")
        val file2 = File(dir2, "sample.pdf")

        val builder = SamplePdfBuilder()
        val sha1 = builder.build(file1)
        val sha2 = builder.build(file2)

        assertTrue("first build must produce a non-empty PDF", file1.length() > 10_000L)
        assertEquals("deterministic SHA-256 across builds", sha1, sha2)
        assertArrayEquals("deterministic PDF bytes across builds", file1.readBytes(), file2.readBytes())
        assertEquals(sha1, sha256Hex(file1.readBytes()))

        val pfd = ParcelFileDescriptor.open(file1, ParcelFileDescriptor.MODE_READ_ONLY)
        try {
            val renderer = PdfRenderer(pfd)
            try {
                assertEquals(SampleDeckContent.PAGE_COUNT, renderer.pageCount)
                assertEquals(SampleDeckContent.pages.size, renderer.pageCount)
            } finally {
                renderer.close()
            }
        } finally {
            pfd.close()
        }
    }

    @Test
    fun renderedSamplePagesContainNonEmptyPixels() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(context.cacheDir, "sample-pdf-render").apply { mkdirs() }
        val file = File(dir, "sample-render.pdf")
        SamplePdfBuilder().build(file)

        val laserIndex = SampleDeckContent.pages.indexOfFirst { it.diagram == SampleDiagram.LASER_GRID }
        val indices = listOf(0, laserIndex).distinct()

        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        try {
            val renderer = PdfRenderer(pfd)
            try {
                indices.forEach { index ->
                    val page = renderer.openPage(index)
                    try {
                        val width = 480
                        val height = (width.toLong() * page.height / page.width).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        try {
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val nonWhite = countNonWhitePixels(bitmap)
                            assertTrue(
                                "page $index must render visible content, non-white pixels=$nonWhite",
                                nonWhite > 1_000,
                            )
                        } finally {
                            bitmap.recycle()
                        }
                    } finally {
                        page.close()
                    }
                }
            } finally {
                renderer.close()
            }
        } finally {
            pfd.close()
        }
    }

    private fun countNonWhitePixels(bitmap: Bitmap): Int {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        var count = 0
        for (pixel in pixels) {
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            // Anything materially darker than white counts as drawn content.
            if (r < 245 || g < 245 || b < 245) count++
        }
        return count
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hex = "0123456789abcdef"
        return digest.joinToString("") { b ->
            val value = b.toInt() and 0xFF
            "${hex[value shr 4]}${hex[value and 0x0F]}"
        }
    }
}
