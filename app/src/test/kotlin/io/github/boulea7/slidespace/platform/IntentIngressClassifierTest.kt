package io.github.boulea7.slidespace.platform

import io.github.boulea7.slidespace.import.UriSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Plain-JVM contract tests for the pure [IntentIngress] classifier (WP5).
 * No Android framework, no machine state: every case is an explicit
 * (action, data, mime) triple.
 */
class IntentIngressClassifierTest {

    @Test
    fun viewPdfMimeClassifiesAsOneShot() {
        val source = IntentIngress.classify(
            action = IntentIngress.ACTION_VIEW,
            dataString = "content://com.android.providers.downloads/documents/12",
            mimeType = "application/pdf",
        )
        assertTrue(source is UriSource.OneShot)
        assertEquals(
            "content://com.android.providers.downloads/documents/12",
            (source as UriSource.OneShot).uriString,
        )
        assertEquals(io.github.boulea7.slidespace.domain.UriKind.ONE_SHOT, source.kind)
    }

    @Test
    fun sendPdfMimeClassifiesAsOneShot() {
        val source = IntentIngress.classify(
            action = IntentIngress.ACTION_SEND,
            dataString = "content://media/external/file/42",
            mimeType = "application/pdf",
        )
        assertTrue(source is UriSource.OneShot)
    }

    @Test
    fun pdfMimeWithParametersIsAccepted() {
        val source = IntentIngress.classify(
            action = IntentIngress.ACTION_VIEW,
            dataString = "content://x/y",
            mimeType = "application/pdf; charset=utf-8",
        )
        assertTrue(source is UriSource.OneShot)
    }

    @Test
    fun pdfExtensionFallbackWorksWithoutMimeAndIsCaseInsensitive() {
        val upper = IntentIngress.classify(
            action = IntentIngress.ACTION_VIEW,
            dataString = "file:///sdcard/Documents/Lecture.PDF",
            mimeType = null,
        )
        assertTrue("uppercase .PDF suffix must classify", upper is UriSource.OneShot)

        val lower = IntentIngress.classify(
            action = IntentIngress.ACTION_SEND,
            dataString = "/data/local/tmp/deck.pdf",
            mimeType = "",
        )
        assertTrue(lower is UriSource.OneShot)
    }

    @Test
    fun pdfExtensionWithQueryStringIsAccepted() {
        val source = IntentIngress.classify(
            action = IntentIngress.ACTION_VIEW,
            dataString = "content://provider/document/report.pdf?token=abc#page2",
            mimeType = null,
        )
        assertTrue(source is UriSource.OneShot)
    }

    @Test
    fun contentUriWithoutPdfMimeOrExtensionReturnsNull() {
        assertNull(
            IntentIngress.classify(
                action = IntentIngress.ACTION_VIEW,
                dataString = "content://com.android.providers.media.documents/document/1001",
                mimeType = null,
            ),
        )
    }

    @Test
    fun nonPdfMimeReturnsNullEvenWithPdfLikeAction() {
        assertNull(
            IntentIngress.classify(
                action = IntentIngress.ACTION_VIEW,
                dataString = "content://x/photo",
                mimeType = "image/png",
            ),
        )
        assertNull(
            IntentIngress.classify(
                action = IntentIngress.ACTION_SEND,
                dataString = "content://x/photo",
                mimeType = "image/jpeg",
            ),
        )
    }

    @Test
    fun nonIngressActionsReturnNull() {
        assertNull(
            IntentIngress.classify(
                action = "android.intent.action.MAIN",
                dataString = "file:///x/deck.pdf",
                mimeType = "application/pdf",
            ),
        )
        assertNull(
            IntentIngress.classify(
                action = null,
                dataString = "file:///x/deck.pdf",
                mimeType = "application/pdf",
            ),
        )
    }

    @Test
    fun missingDataReturnsNull() {
        assertNull(IntentIngress.classify(IntentIngress.ACTION_VIEW, null, "application/pdf"))
        assertNull(IntentIngress.classify(IntentIngress.ACTION_VIEW, "  ", "application/pdf"))
    }

    @Test
    fun mimeToExtMapsFrozenPdfAndImageTypes() {
        assertEquals("pdf", IntentIngress.mimeToExt("application/pdf"))
        assertEquals("pdf", IntentIngress.mimeToExt("application/pdf; charset=binary"))
        assertEquals("jpg", IntentIngress.mimeToExt("image/jpeg"))
        assertEquals("png", IntentIngress.mimeToExt("image/png"))
        assertEquals("webp", IntentIngress.mimeToExt("image/webp"))
        assertEquals("", IntentIngress.mimeToExt("text/plain"))
        assertEquals("", IntentIngress.mimeToExt(null))
        assertEquals("", IntentIngress.mimeToExt(""))
    }
}
