package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.domain.Clock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Outcome of a recovery read (SPEC 5.8 read order main -> .bak -> quarantine). */
enum class RecoveryOutcome {
    /** The main file existed and parsed as JSON. */
    MAIN,

    /** The main file was missing/unreadable/invalid; a valid `.bak` was used. */
    BACKUP,

    /** Main and backup were both unusable; the files were renamed to `.corrupt-<epoch>`. */
    QUARANTINED,

    /** Neither main nor backup exists (first install / no data). */
    MISSING,
}

/** A recovered JSON text plus how it was recovered. */
data class RecoveryRead(val text: String, val outcome: RecoveryOutcome)

/**
 * Atomic JSON file discipline for SlideSpace (SPEC sections 5.8 / 10):
 *
 * - root directory is `filesDir/slidespace` in production (tests inject a
 *   JUnit TemporaryFolder); the five kind directories are `decks/`,
 *   `notes/`, `bookmarks/`, `resume/`, `dwell/`.
 * - [writeAtomic] / [writeRawAtomic] write `<name>.tmp`, flush and
 *   `FileDescriptor.sync()`, copy the previous main file to `<name>.bak`,
 *   then atomically rename the tmp over the main (falling back to
 *   `Files.move(REPLACE_EXISTING)` when `File.renameTo` returns false).
 * - [readWithRecovery] reads main -> `.bak`; when both are missing or
 *   unparseable the existing files are isolated as `<name>.corrupt-<epochMs>`
 *   (epoch from the injected [Clock], deterministic in tests) and `null` is
 *   returned so stores start from empty data.
 *
 * This class depends only on `java.io`/`java.nio` and the platform `org.json`
 * API (the real `org.json:json` artifact is on the unit-test classpath), so
 * every behaviour is testable on the plain JVM with TemporaryFolder.
 */
class JsonAtomicStore(
    val rootDir: File,
    private val clock: Clock = SystemEpochClock,
) {

    val decksDir: File = File(rootDir, DIR_DECKS)
    val notesDir: File = File(rootDir, DIR_NOTES)
    val bookmarksDir: File = File(rootDir, DIR_BOOKMARKS)
    val resumeDir: File = File(rootDir, DIR_RESUME)
    val dwellDir: File = File(rootDir, DIR_DWELL)

    /** Create the root and all five kind directories (idempotent). */
    fun ensureLayout() {
        listOf(rootDir, decksDir, notesDir, bookmarksDir, resumeDir, dwellDir).forEach { dir ->
            dir.mkdirs()
        }
    }

    /** Write `<dir>/<sha>.json` atomically with backup/recovery discipline. */
    fun writeAtomic(dir: File, sha: String, json: String) {
        writeRawAtomic(File(dir, "$sha.json"), json)
    }

    /** Write an arbitrary main file (e.g. `settings.json`, `decks-index.json`). */
    fun writeRawAtomic(main: File, json: String) {
        val parent = main.parentFile
            ?: throw IllegalArgumentException("atomic write target has no parent: $main")
        parent.mkdirs()

        val tmp = File(parent, main.name + TMP_SUFFIX)
        val backup = File(parent, main.name + BAK_SUFFIX)

        // 1. Write the new payload to the tmp file and force it to disk.
        java.io.FileOutputStream(tmp).use { output ->
            output.write(json.toByteArray(StandardCharsets.UTF_8))
            output.flush()
            output.fd.sync()
        }

        // 2. Preserve the previous main as .bak (only when a main exists).
        if (main.isFile) {
            Files.copy(main.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }

        // 3. Atomically publish tmp -> main; fall back to NIO replace move.
        if (!tmp.renameTo(main)) {
            Files.move(tmp.toPath(), main.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    /**
     * Read `<dir>/<sha>.json` with main -> `.bak` -> quarantine recovery.
     * Returns the JSON text, or null when no readable content exists (missing
     * or both copies corrupted and quarantined).
     */
    fun readWithRecovery(dir: File, sha: String): String? =
        readRecovery(File(dir, "$sha.json"))?.let { read ->
            if (read.outcome == RecoveryOutcome.QUARANTINED) null else read.text
        }

    /** Detailed recovery result including the recovery outcome. */
    fun readWithRecoveryDetailed(dir: File, sha: String): RecoveryRead? =
        readRecovery(File(dir, "$sha.json"))

    /** Recovery for a raw root-level file such as `settings.json`. */
    fun readRawWithRecovery(main: File): String? =
        readRecovery(main)?.let { read ->
            if (read.outcome == RecoveryOutcome.QUARANTINED) null else read.text
        }

    /** Detailed recovery for a raw root-level file. */
    fun readRawWithRecoveryDetailed(main: File): RecoveryRead? = readRecovery(main)

    private fun readRecovery(main: File): RecoveryRead? {
        val parent = main.parentFile ?: return null
        val backup = File(parent, main.name + BAK_SUFFIX)

        val mainText = main.readUtf8OrNull()
        if (mainText != null && isValidJson(mainText)) {
            return RecoveryRead(mainText, RecoveryOutcome.MAIN)
        }

        val backupText = backup.readUtf8OrNull()
        if (backupText != null && isValidJson(backupText)) {
            return RecoveryRead(backupText, RecoveryOutcome.BACKUP)
        }

        // Both copies are missing or unusable: isolate whatever exists.
        val epochMs = clock.currentTimeMillis()
        var quarantined = false
        if (main.isFile) {
            val quarantine = File(parent, "${main.name}.corrupt-$epochMs")
            main.renameTo(quarantine)
            quarantined = true
        }
        if (backup.isFile) {
            val backupQuarantine = File(parent, "${backup.name}.corrupt-$epochMs")
            backup.renameTo(backupQuarantine)
            quarantined = true
        }
        return if (quarantined) {
            RecoveryRead(text = "", outcome = RecoveryOutcome.QUARANTINED)
        } else {
            null
        }
    }

    /**
     * Delete the whole SlideSpace root contents and rebuild the five empty
     * kind directories (privacy "clear all data"). Root-level files such as
     * `settings.json` and `decks-index.json` are removed with the contents.
     */
    fun clearAllSlidespace() {
        if (rootDir.exists()) {
            rootDir.listFiles()?.forEach { child -> child.deleteRecursively() }
        }
        ensureLayout()
    }

    /**
     * Delete one deck's app-private artifacts for [sha]:
     * - `decks/<sha>.<ext>` canonical single-file copies and `decks/<sha>/`
     *   image-group directory;
     * - `notes|bookmarks|resume|dwell/<sha>.json` plus `.bak`/`.tmp`/
     *   `.corrupt-*` siblings.
     * The user's original SAF files are never touched.
     */
    fun deleteDeckData(sha: String) {
        decksDir.listFiles()?.forEach { file ->
            if (file.name == sha || file.name.startsWith("$sha.")) {
                file.deleteRecursively()
            }
        }
        listOf(notesDir, bookmarksDir, resumeDir, dwellDir).forEach { dir ->
            dir.listFiles()?.forEach { file ->
                if (file.name.startsWith("$sha.json")) {
                    file.delete()
                }
            }
        }
    }

    private fun File.readUtf8OrNull(): String? =
        if (isFile) runCatching { readText(StandardCharsets.UTF_8) }.getOrNull() else null

    private fun isValidJson(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        return try {
            JSONObject(trimmed)
            true
        } catch (jsonObjectFailure: Exception) {
            try {
                JSONArray(trimmed)
                true
            } catch (jsonArrayFailure: Exception) {
                false
            }
        }
    }

    companion object {
        const val DIR_DECKS: String = "decks"
        const val DIR_NOTES: String = "notes"
        const val DIR_BOOKMARKS: String = "bookmarks"
        const val DIR_RESUME: String = "resume"
        const val DIR_DWELL: String = "dwell"

        const val TMP_SUFFIX: String = ".tmp"
        const val BAK_SUFFIX: String = ".bak"
    }
}

/** JVM/Android-safe system clock used when no [Clock] is injected. */
private object SystemEpochClock : Clock {
    override fun nanoTime(): Long = System.nanoTime()
    override fun currentTimeMillis(): Long = System.currentTimeMillis()
}
