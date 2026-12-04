package io.github.boulea7.slidespace.import

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import io.github.boulea7.slidespace.app.UriSource as AppUriSource
import io.github.boulea7.slidespace.app.ports.ImportOutcome as PortImportOutcome
import io.github.boulea7.slidespace.app.ports.ImportPort
import io.github.boulea7.slidespace.app.ports.ImportReport as PortImportReport
import java.io.File
import java.io.IOException

/**
 * Production [ImportPort] adapter (task WP5 glue): bridges the controller's
 * WP3 source descriptor [AppUriSource] to the pure pipeline [DeckImporter] and
 * supplies the Android `ContentResolver` stream opener plus the display name
 * resolved from SAF `OpenableColumns` / the URI path.
 *
 * The controller already invokes [importPdf] on the single `slidespace-io`
 * executor, so every file/ContentResolver call here stays off the main thread.
 *
 * The built-in sample ([AppUriSource.AssetSample], S18) is installed by the
 * WP6 sample pipeline through [sampleInstaller]; until it is wired the adapter
 * returns a `pdf_open_failed` outcome rather than touching Android PDF APIs.
 */
class DeckImportPort(
    private val appContext: Context,
    private val importer: DeckImporter,
    private val sampleInstaller: ((onProgress: (done: Int, total: Int) -> Unit) -> PortImportOutcome)? = null,
) : ImportPort {

    override fun importPdf(
        source: AppUriSource,
        onProgress: (done: Int, total: Int) -> Unit,
    ): PortImportOutcome {
        if (source is AppUriSource.AssetSample) {
            return sampleInstaller?.invoke(onProgress)
                ?: PortImportOutcome(
                    deck = null,
                    report = PortImportReport(failed = listOf(BadFile.Companion.REASON_PDF_OPEN_FAILED)),
                    failureReasonKey = BadFile.Companion.REASON_PDF_OPEN_FAILED,
                )
        }

        val pipelineSource = source.toPipelineSource()
        val displayName = resolveDisplayName(source)
        val outcome = importer.importPdf(
            source = pipelineSource,
            openStream = { uriString ->
                val uri = Uri.parse(uriString)
                appContext.contentResolver.openInputStream(uri)?.buffered()
                    ?: throw IOException("ContentResolver returned no input stream for $uriString")
            },
            displayName = displayName,
            onProgress = onProgress,
        )
        return outcome.toPortOutcome()
    }

    private fun AppUriSource.toPipelineSource(): UriSource = when (this) {
        is AppUriSource.SafDoc -> UriSource.SafDoc(uri)
        is AppUriSource.OneShot -> UriSource.OneShot(uri)
        // P1 tree children are single documents at the PDF/image boundary;
        // treat them as SAF documents with best-effort persistence.
        is AppUriSource.SafTreeChild -> UriSource.SafDoc(uri)
        AppUriSource.AssetSample -> error("AssetSample is handled before mapping")
    }

    private fun ImportOutcome.toPortOutcome(): PortImportOutcome = PortImportOutcome(
        deck = deck,
        report = PortImportReport(
            imported = report.okPages,
            failed = report.badFiles.map { it.reasonKey },
            partial = report.badFiles.isNotEmpty() && deck != null,
        ),
        canonicalFile = canonicalFile,
        failureReasonKey = report.badFiles.firstOrNull()?.reasonKey,
    )

    /**
     * Resolve a human-readable file name: SAF `OpenableColumns.DISPLAY_NAME`
     * for content URIs, the last path segment for file/other URIs, then a
     * generic fallback. Never throws (name resolution is best-effort).
     */
    private fun resolveDisplayName(source: AppUriSource): String {
        val uriString = when (source) {
            is AppUriSource.SafDoc -> source.uri
            is AppUriSource.OneShot -> source.uri
            is AppUriSource.SafTreeChild -> source.uri
            AppUriSource.AssetSample -> return SAMPLE_DISPLAY_NAME_FALLBACK
        }
        return runCatching { queryDisplayName(uriString) }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: pathDisplayName(uriString)
            ?: "document.pdf"
    }

    private fun queryDisplayName(uriString: String): String? {
        val uri = Uri.parse(uriString)
        if (uri.scheme != "content") return null
        appContext.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return null
    }

    private fun pathDisplayName(uriString: String): String? {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file") {
            return uri.path?.let { File(it).name.takeIf { name -> name.isNotBlank() } }
        }
        val lastSegment = uriString.substringBefore('?').trimEnd('/').substringAfterLast('/')
        return lastSegment.takeIf { it.isNotBlank() && it.contains('.') }
    }

    private companion object {
        const val SAMPLE_DISPLAY_NAME_FALLBACK: String = "10-Minute Spatial Slides.pdf"
    }
}
