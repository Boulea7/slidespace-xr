package io.github.boulea7.slidespace.sample

import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Builds the pure-Kotlin [SampleDeckContent] into an original 16:9 PDF with
 * `android.graphics.pdf.PdfDocument` (SPEC 7.2 / S18, task WP6).
 *
 * Page composition and every drawing primitive live in
 * [SampleSlideArtRenderer], the same deterministic 960x540 painter used by
 * the Robolectric/JVM store screenshot fixtures; this class only owns the
 * PDF container, the atomic-ish write and the returned SHA-256. The layout is
 * fully fixed (deterministic positions, no timestamps or randomness) so two
 * builds of the same content produce identical SHA-256 bytes;
 * `SamplePdfBuilderInstrumentedTest` locks that on device.
 *
 * The PDF is written to `<output>.tmp`, flushed + `fd.sync()`ed and renamed
 * over [outputFile] (atomic-ish replace with a NIO fallback); the returned
 * value is the SHA-256 of the produced file bytes.
 */
class SamplePdfBuilder {

    /** Build the sample PDF at [outputFile] and return its content SHA-256 hex. */
    fun build(outputFile: File): String {
        outputFile.parentFile?.mkdirs()
        val document = PdfDocument()
        try {
            SampleDeckContent.pages.forEach { page ->
                val info = PdfDocument.PageInfo.Builder(
                    SampleDeckContent.PAGE_WIDTH_PT,
                    SampleDeckContent.PAGE_HEIGHT_PT,
                    page.index + 1,
                ).create()
                val pdfPage = document.startPage(info)
                SampleSlideArtRenderer.drawPage(pdfPage.canvas, page)
                document.finishPage(pdfPage)
            }
            val tmp = File(outputFile.parentFile, outputFile.name + TMP_SUFFIX)
            FileOutputStream(tmp).use { output ->
                document.writeTo(output)
                output.flush()
                output.fd.sync()
            }
            if (!tmp.renameTo(outputFile)) {
                Files.move(tmp.toPath(), outputFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            document.close()
        }
        return sha256Hex(outputFile.readBytes())
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hex = "0123456789abcdef"
        return digest.joinToString("") { b ->
            val value = b.toInt() and 0xFF
            "${hex[value shr 4]}${hex[value and 0x0F]}"
        }
    }

    private companion object {
        const val TMP_SUFFIX: String = ".tmp"
    }
}
