package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.app.ports.DataClearPort
import java.io.File

/**
 * Production [DataClearPort] (SPEC 8.3, task WP6 assembly).
 *
 * All deletion is confined to the app-private `filesDir/slidespace` root:
 * - [clearAll] deletes the whole root (canonical deck copies, the
 *   decks-index and every JSON kind including `.bak` / `.corrupt-*` files)
 *   and rebuilds the five empty kind directories.
 * - [deleteDeckData] removes one deck's canonical `<sha>.<ext>` file(s) and
 *   its multi-image `decks/<sha>/` group directory plus the four
 *   `<kind>/<sha>.json*` families (main, `.bak`, `.corrupt-<epoch>`).
 *
 * User SAF originals are never touched: this class only lists/deletes files
 * inside [rootDir].
 */
class SlidespaceDataClear(
    private val rootDir: File,
) : DataClearPort {

    override fun clearAll() {
        rootDir.deleteRecursively()
        rootDir.mkdirs()
        KIND_DIRS.forEach { name -> File(rootDir, name).mkdirs() }
    }

    override fun deleteDeckData(sha: String) {
        val decksDir = File(rootDir, DECKS_DIR)
        // Single-file canonical copies: <sha>.pdf / <sha>.jpg / ...
        decksDir.listFiles { file ->
            file.isFile && file.name.startsWith("$sha.")
        }?.forEach { it.delete() }
        // Multi-image group directory decks/<sha>/ (S02).
        File(decksDir, sha).deleteRecursively()
        // Four JSON kinds plus atomic backups and quarantine siblings.
        KIND_DIRS.drop(1).forEach { dirName ->
            val dir = File(rootDir, dirName)
            dir.listFiles { file -> file.isFile && file.name.startsWith("$sha.json") }
                ?.forEach { it.delete() }
        }
    }

    private companion object {
        const val DECKS_DIR: String = "decks"

        /** Root subdirectories in storage-layout order (decks + four JSON kinds). */
        val KIND_DIRS: List<String> = listOf("decks", "notes", "bookmarks", "resume", "dwell")
    }
}
