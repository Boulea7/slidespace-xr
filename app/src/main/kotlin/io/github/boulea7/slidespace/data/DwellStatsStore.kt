package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.app.ports.DwellPort
import io.github.boulea7.slidespace.app.ports.DwellStats
import org.json.JSONObject

/**
 * Dwell statistics store for `dwell/<sha>.json` (SPEC 5.8):
 * `{schemaVersion:1, perPageMs:{"0":12300,"3":41200}, totalMs:53500}`.
 *
 * The controller loads the map on deck open, banks settled segments into it
 * (adding to previously settled values via [io.github.boulea7.slidespace.domain.DwellTimer])
 * and saves the merged map wholesale on every page change / stop, so earlier
 * pages are never overwritten by a later save.
 */
class DwellStatsStore(private val json: JsonAtomicStore) : DwellPort {

    override fun load(sha: String): DwellStats {
        val text = json.readWithRecovery(json.dwellDir, sha) ?: return DwellStats()
        return parse(text)
    }

    override fun save(sha: String, perPageMs: Map<Int, Long>, totalMs: Long) {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        val perPage = JSONObject()
        perPageMs.toSortedMap().forEach { (page, millis) ->
            perPage.put(page.toString(), millis)
        }
        root.put("perPageMs", perPage)
        root.put("totalMs", totalMs)
        json.writeAtomic(json.dwellDir, sha, root.toString())
    }

    private fun parse(text: String): DwellStats {
        val root = JSONObject(text)
        val perPage = LinkedHashMap<Int, Long>()
        root.optJSONObject("perPageMs")?.let { object_ ->
            val keys = object_.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val page = key.toIntOrNull() ?: continue
                perPage[page] = object_.optLong(key, 0L)
            }
        }
        return DwellStats(
            perPageMs = perPage,
            totalMs = root.optLong("totalMs", perPage.values.sum()),
        )
    }

    companion object {
        const val SCHEMA_VERSION: Int = 1
    }
}
