package io.github.boulea7.slidespace.import

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri

/**
 * Best-effort SAF persistable-read grant seam (SPEC 5.7 step 1 / section 8.4).
 *
 * For `SAF_DOC` sources the importer calls [tryTake] so the copied hash deck
 * keeps working even if the original SAF grant is later revoked (the app only
 * ever reads its private copy after import, so this is purely defensive).
 * Every failure is reported as `persistFailed` and never blocks the import.
 *
 * The interface is JVM-testable with fakes/throwing doubles; the production
 * implementation touches the Android [ContentResolver].
 */
interface PersistPermission {

    /**
     * Attempt to persist read permission for [uriString]. Returns true when
     * the platform accepted the grant; false (or any thrown exception) means
     * the grant could not be persisted. Implementations must not throw.
     */
    fun tryTake(uriString: String): Boolean
}

/**
 * Production [PersistPermission] backed by
 * [ContentResolver.takePersistableUriPermission] with the read flag. The call
 * is wrapped in `runCatching`: a picker intent without
 * `FLAG_GRANT_PERSISTABLE_URI_PERMISSION` (or a non-SAF URI) raises
 * SecurityException, which is a recorded `persistFailed`, not an import error.
 */
class ContentResolverPersistPermission(
    private val contentResolver: ContentResolver,
) : PersistPermission {

    override fun tryTake(uriString: String): Boolean = try {
        val uri = Uri.parse(uriString)
        contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
        true
    } catch (_: Throwable) {
        false
    }
}
