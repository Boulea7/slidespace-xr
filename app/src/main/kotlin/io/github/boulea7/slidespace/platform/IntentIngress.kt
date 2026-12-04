package io.github.boulea7.slidespace.platform

import io.github.boulea7.slidespace.import.UriSource

/**
 * Pure classifier for external PDF ingress intents (SPEC 3.3/3.4, S01, WP5).
 *
 * It has no Android framework dependency at runtime (the action constants are
 * the frozen framework string values) so [IntentIngressClassifierTest] runs
 * on the plain JVM. [SlideActivity] feeds it the cold-start `intent` and every
 * `onNewIntent` (the activity is `singleTask`).
 *
 * Classification rule (P0 PDF cut):
 * - action is `ACTION_VIEW` or `ACTION_SEND`;
 * - and the MIME type is exactly `application/pdf` (parameters ignored), OR
 *   the URI's last path segment ends with `.pdf` (suffix fallback for viewers
 *   that omit the MIME type);
 * - the result is always a one-shot [UriSource.OneShot]: the external URI is
 *   read once and copied into the private hash store. SAF OpenDocument picks
 *   go through the Activity Result launcher and produce [UriSource.SafDoc].
 *
 * Anything else (other actions, image MIME in the P0 cut, missing data)
 * yields null and is ignored.
 */
object IntentIngress {

    /** `android.content.Intent.ACTION_VIEW` (compile-time framework constant value). */
    const val ACTION_VIEW: String = "android.intent.action.VIEW"

    /** `android.content.Intent.ACTION_SEND` (compile-time framework constant value). */
    const val ACTION_SEND: String = "android.intent.action.SEND"

    const val MIME_PDF: String = "application/pdf"
    const val MIME_JPEG: String = "image/jpeg"
    const val MIME_PNG: String = "image/png"
    const val MIME_WEBP: String = "image/webp"

    /**
     * Classify an incoming intent. Returns the one-shot PDF source, or null
     * when the intent is not a P0 PDF ingress.
     */
    fun classify(action: String?, dataString: String?, mimeType: String?): UriSource? {
        if (action != ACTION_VIEW && action != ACTION_SEND) return null
        val uri = dataString?.takeIf { it.isNotBlank() } ?: return null

        val pdfByMime = normalizeMime(mimeType) == MIME_PDF
        val pdfByExtension = hasPdfExtension(uri)
        if (!pdfByMime && !pdfByExtension) return null

        return UriSource.OneShot(uri)
    }

    /**
     * Map a MIME type to the canonical file extension used for single-file
     * copies. Unknown/empty MIME maps to the empty string (callers fall back
     * to the display name / `pdf` for the P0 PDF path).
     */
    fun mimeToExt(mimeType: String?): String = when (normalizeMime(mimeType)) {
        MIME_PDF -> "pdf"
        MIME_JPEG -> "jpg"
        MIME_PNG -> "png"
        MIME_WEBP -> "webp"
        else -> ""
    }

    /** Lower-cased MIME without parameters (e.g. `application/pdf; charset=...`). */
    fun normalizeMime(mimeType: String?): String =
        mimeType?.substringBefore(';')?.trim()?.lowercase().orEmpty()

    /** True when the last path segment of [uriString] has a `.pdf` extension. */
    fun hasPdfExtension(uriString: String): Boolean {
        val withoutQuery = uriString.substringBefore('?').substringBefore('#')
        val lastSegment = withoutQuery.trimEnd('/').substringAfterLast('/')
        val dot = lastSegment.lastIndexOf('.')
        if (dot <= 0 || dot == lastSegment.length - 1) return false
        return lastSegment.substring(dot + 1).lowercase() == "pdf"
    }
}
