package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.app.ports.ResumePort
import org.json.JSONObject

/** A parsed resume record. */
data class ResumeRead(val pageIndex: Int, val updatedAtEpochMs: Long)

/**
 * Resume position store for `resume/<sha>.json` (SPEC 5.8 / S12):
 * `{schemaVersion:1, pageIndex:5, updatedAtEpochMs:1796350200000}`.
 *
 * [load] without a page count returns the stored index after basic validity
 * (non-negative, schema 1). The controller additionally validates against the
 * deck page count; tests can pass [pageCount] to exercise the out-of-range
 * rejection at the store boundary. Malformed JSON / wrong schema / negative
 * index yield null.
 */
class ResumeStore(private val json: JsonAtomicStore) : ResumePort {

    override fun load(sha: String): Int? = loadDetailed(sha, pageCount = null)?.pageIndex

    /** Load and reject indices outside `0..pageCount-1`. */
    fun load(sha: String, pageCount: Int): Int? =
        loadDetailed(sha, pageCount)?.pageIndex

    /** Parse the resume file with optional upper-bound validation. */
    fun loadDetailed(sha: String, pageCount: Int? = null): ResumeRead? {
        val text = json.readWithRecovery(json.resumeDir, sha) ?: return null
        return try {
            val root = JSONObject(text)
            if (root.optInt("schemaVersion", 0) != SCHEMA_VERSION) return null
            if (!root.has("pageIndex") || root.isNull("pageIndex")) return null
            val index = root.getInt("pageIndex")
            if (index < 0) return null
            if (pageCount != null && index >= pageCount) return null
            ResumeRead(index, root.optLong("updatedAtEpochMs", 0L))
        } catch (failure: Exception) {
            null
        }
    }

    override fun save(sha: String, index: Int, epochMs: Long) {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("pageIndex", index)
        root.put("updatedAtEpochMs", epochMs)
        json.writeAtomic(json.resumeDir, sha, root.toString())
    }

    companion object {
        const val SCHEMA_VERSION: Int = 1
    }
}
