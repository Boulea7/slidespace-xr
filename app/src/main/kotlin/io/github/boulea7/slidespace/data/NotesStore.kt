package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.app.ports.Debouncer
import io.github.boulea7.slidespace.app.ports.NotesPort
import io.github.boulea7.slidespace.domain.Clock
import org.json.JSONObject

/**
 * Result of a detailed notes load. [recoveredFromBackup] is true when the main
 * file was truncated/corrupt and the `.bak` copy was used (the controller can
 * surface the `notes_corrupt_recovered` banner key); [quarantined] is true
 * when both copies were bad and isolated.
 */
data class NotesLoadResult(
    val notes: Map<Int, String>,
    val recoveredFromBackup: Boolean = false,
    val quarantined: Boolean = false,
)

/**
 * Notes store for `notes/<sha>.json` (SPEC 5.8):
 * `{schemaVersion:1, deckSha256, updatedAtEpochMs, notes:{"0":"…"}}`.
 * Page keys are 0-based index strings; empty pages are omitted from the
 * table. Rapid edits coalesce through the injected [Debouncer] (500 ms, same
 * key per deck); [flush] writes every pending deck immediately.
 *
 * Methods are synchronous and are called by the controller on the
 * `slidespace-io` executor; the debouncer in production is IO-backed.
 */
class NotesStore(
    private val json: JsonAtomicStore,
    private val clock: Clock,
    private val debouncer: Debouncer,
) : NotesPort {

    /** Pending page->text maps per deck sha, seeded from disk on first edit. */
    private val pending = LinkedHashMap<String, MutableMap<Int, String>>()

    /** Number of atomic file writes performed (tests/diagnostics). */
    @Volatile
    var writeCount: Int = 0
        private set

    override fun load(sha: String): Map<Int, String> = loadDetailed(sha).notes

    /** Load notes together with the recovery outcome. */
    fun loadDetailed(sha: String): NotesLoadResult {
        val read = json.readWithRecoveryDetailed(json.notesDir, sha)
            ?: return NotesLoadResult(emptyMap())
        if (read.outcome == RecoveryOutcome.QUARANTINED) {
            return NotesLoadResult(emptyMap(), quarantined = true)
        }
        return NotesLoadResult(
            notes = parseNotes(read.text),
            recoveredFromBackup = read.outcome == RecoveryOutcome.BACKUP,
        )
    }

    override fun saveDebounced(sha: String, page: Int, text: String) {
        val map = pending.getOrPut(sha) { loadDetailed(sha).notes.toMutableMap() }
        if (text.isEmpty()) {
            map.remove(page)
        } else {
            map[page] = text
        }
        // Same key per deck: repeated keystrokes replace the pending action,
        // so a burst of edits produces exactly one coalesced write.
        debouncer.schedule(NOTES_KEY_PREFIX + sha, DEBOUNCE_MS) { writeNow(sha) }
    }

    override fun flush() {
        // Snapshot keys: writeNow does not mutate the pending map keys.
        pending.keys.toList().forEach { sha -> writeNow(sha) }
    }

    /** Immediately atomically write the current pending map for [sha]. */
    fun writeNow(sha: String) {
        val map = pending[sha] ?: return
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("deckSha256", sha)
        root.put("updatedAtEpochMs", clock.currentTimeMillis())
        val notes = JSONObject()
        map.toSortedMap().forEach { (page, text) ->
            if (text.isNotEmpty()) notes.put(page.toString(), text)
        }
        root.put("notes", notes)
        json.writeAtomic(json.notesDir, sha, root.toString())
        writeCount++
    }

    private fun parseNotes(text: String): Map<Int, String> {
        val root = JSONObject(text)
        val notes = root.optJSONObject("notes") ?: return emptyMap()
        val result = LinkedHashMap<Int, String>()
        val keys = notes.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val page = key.toIntOrNull() ?: continue
            val value = notes.optString(key, "")
            if (value.isNotEmpty()) result[page] = value
        }
        return result
    }

    companion object {
        const val SCHEMA_VERSION: Int = 1
        const val DEBOUNCE_MS: Long = 500L
        const val NOTES_KEY_PREFIX: String = "notes:"
    }
}
