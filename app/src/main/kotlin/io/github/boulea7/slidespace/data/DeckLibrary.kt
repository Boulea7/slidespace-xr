package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.app.DeckSummary
import io.github.boulea7.slidespace.app.ports.LibraryPort
import io.github.boulea7.slidespace.domain.Clock
import io.github.boulea7.slidespace.domain.DeckKind
import io.github.boulea7.slidespace.domain.UriKind
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Deck library index at `<root>/decks-index.json` (SPEC 5.7): a JSON array of
 * [DeckSummary] rows with `schemaVersion` carried per row convention? The
 * index itself is a bare array of summary objects (the WP1 contract); a bad
 * index is isolated as `decks-index.json.corrupt-<epoch>` by
 * [JsonAtomicStore] and [list] returns an empty library.
 *
 * [upsert] replaces the row with the same [DeckSummary.id] and rewrites the
 * whole index sorted by `lastOpenedAtEpochMs` descending (most recent first).
 * All methods are synchronous and run on the `slidespace-io` executor.
 */
class DeckLibrary(
    private val json: JsonAtomicStore,
    private val clock: Clock,
) : LibraryPort {

    override fun list(): List<DeckSummary> {
        val read = json.readRawWithRecoveryDetailed(indexFile()) ?: return emptyList()
        if (read.outcome == RecoveryOutcome.QUARANTINED) return emptyList()
        return parseIndex(read.text)
    }

    override fun upsert(summary: DeckSummary) {
        val current = list().toMutableList()
        val index = current.indexOfFirst { it.id == summary.id }
        if (index >= 0) {
            current[index] = summary
        } else {
            current.add(summary)
        }
        writeIndex(current.sortedByDescending { it.lastOpenedAtEpochMs })
    }

    /** Mark a deck as opened now and rewrite the index ordering. */
    fun touchOpened(id: String) {
        val current = list()
        val index = current.indexOfFirst { it.id == id }
        if (index < 0) return
        upsert(current[index].copy(lastOpenedAtEpochMs = clock.currentTimeMillis()))
    }

    override fun remove(id: String) {
        writeIndex(list().filterNot { it.id == id })
    }

    private fun writeIndex(summaries: List<DeckSummary>) {
        val array = JSONArray()
        summaries.forEach { summary ->
            val row = JSONObject()
            row.put("id", summary.id)
            row.put("kind", summary.kind.name)
            row.put("sourceName", summary.sourceName)
            row.put("sizeBytes", summary.sizeBytes)
            row.put("pageCount", summary.pageCount)
            row.put("importedAtEpochMs", summary.importedAtEpochMs)
            row.put("lastOpenedAtEpochMs", summary.lastOpenedAtEpochMs)
            row.put("uriKind", summary.uriKind.name)
            row.put("persistFailed", summary.persistFailed)
            array.put(row)
        }
        json.writeRawAtomic(indexFile(), array.toString())
    }

    private fun parseIndex(text: String): List<DeckSummary> = try {
        val array = JSONArray(text)
        val result = ArrayList<DeckSummary>(array.length())
        for (i in 0 until array.length()) {
            val row = array.optJSONObject(i) ?: continue
            val kind = runCatching {
                DeckKind.valueOf(row.optString("kind", DeckKind.PDF.name))
            }.getOrDefault(DeckKind.PDF)
            val uriKind = runCatching {
                UriKind.valueOf(row.optString("uriKind", UriKind.SAF_DOC.name))
            }.getOrDefault(UriKind.SAF_DOC)
            result.add(
                DeckSummary(
                    id = row.getString("id"),
                    kind = kind,
                    sourceName = row.optString("sourceName", ""),
                    sizeBytes = row.optLong("sizeBytes", 0L),
                    pageCount = row.optInt("pageCount", 1).coerceAtLeast(1),
                    importedAtEpochMs = row.optLong("importedAtEpochMs", 0L),
                    lastOpenedAtEpochMs = row.optLong("lastOpenedAtEpochMs", 0L),
                    uriKind = uriKind,
                    persistFailed = row.optBoolean("persistFailed", false),
                ),
            )
        }
        result.sortedByDescending { it.lastOpenedAtEpochMs }
    } catch (failure: Exception) {
        emptyList()
    }

    private fun indexFile(): File = File(json.rootDir, INDEX_FILE)

    companion object {
        const val INDEX_FILE: String = "decks-index.json"
    }
}
