package io.github.boulea7.slidespace.platform

import java.io.File

/**
 * Process bootstrap layout probe (WP7 error contract). The production assembly
 * calls [ensureDataLayout] before wiring stores; if the private data root cannot
 * be created or written (full storage / permission anomaly), the container
 * exposes a storage-error state and the W1 full-screen error card offers
 * [retry] without requesting any Android permission or crashing.
 *
 * The probe is pure `java.io` so it is unit-testable with a temporary directory.
 */
object AppBootstrap {

    /** Private data directory name under `context.filesDir`. */
    const val DATA_DIR_NAME: String = "slidespace"

    /**
     * Create the root and the five JSON kind directories and verify a write +
     * delete round-trip. Returns [Result.success] when the data directory is
     * usable, or the failure for the UI/log.
     */
    fun ensureDataLayout(rootDir: File): Result<Unit> = runCatching {
        rootDir.mkdirs()
        require(rootDir.isDirectory) { "data root is not a directory: ${rootDir.absolutePath}" }
        listOf("decks", "notes", "bookmarks", "resume", "dwell").forEach { kind ->
            File(rootDir, kind).mkdirs()
        }
        val probe = File(rootDir, ".write-probe-${System.nanoTime()}")
        probe.writeText("ok", Charsets.UTF_8)
        require(probe.exists() && probe.length() == 2L) { "write probe failed" }
        probe.delete()
    }
}
