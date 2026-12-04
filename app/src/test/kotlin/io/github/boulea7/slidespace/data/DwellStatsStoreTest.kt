package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.app.ports.DwellStats
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * DwellStatsStore per-page/total codec and merge-preservation tests
 * (SPEC 5.8). The controller merges settled segments into the loaded map and
 * saves the whole map; this test locks the round-trip of that merged shape so
 * a later save never drops earlier pages.
 */
class DwellStatsStoreTest {

    @get:Rule
    val tempFolder: TemporaryFolder = TemporaryFolder()

    private lateinit var json: JsonAtomicStore
    private lateinit var store: DwellStatsStore

    @Before
    fun setUp() {
        json = JsonAtomicStore(tempFolder.newFolder("dwell-root"))
        json.ensureLayout()
        store = DwellStatsStore(json)
    }

    @Test
    fun perPageAndTotalRoundTrip() {
        store.save(SHA, mapOf(0 to 12_300L, 3 to 41_200L), totalMs = 53_500L)

        val loaded = store.load(SHA)
        assertEquals(mapOf(0 to 12_300L, 3 to 41_200L), loaded.perPageMs)
        assertEquals(53_500L, loaded.totalMs)

        val raw = File(json.dwellDir, "$SHA.json").readText(Charsets.UTF_8)
        val root = org.json.JSONObject(raw)
        assertEquals(1, root.getInt("schemaVersion"))
        assertEquals(53_500L, root.getLong("totalMs"))
        val perPage = root.getJSONObject("perPageMs")
        assertEquals(12_300L, perPage.getLong("0"))
        assertEquals(41_200L, perPage.getLong("3"))
    }

    @Test
    fun mergedSavePreservesEarlierPages() {
        // First settlement: page 0 banked.
        store.save(SHA, mapOf(0 to 12_300L), totalMs = 12_300L)

        // Controller loads, adds page 3 settlement and re-saves the merged map.
        val existing = store.load(SHA)
        val merged = LinkedHashMap(existing.perPageMs)
        merged[3] = 41_200L
        val total = merged.values.sum()
        store.save(SHA, merged, total)

        val loaded = store.load(SHA)
        assertEquals(
            DwellStats(perPageMs = mapOf(0 to 12_300L, 3 to 41_200L), totalMs = 53_500L),
            loaded,
        )
    }

    @Test
    fun missingFileReturnsEmptyStats() {
        val stats = store.load("never")
        assertEquals(emptyMap<Int, Long>(), stats.perPageMs)
        assertEquals(0L, stats.totalMs)
    }

    @Test
    fun corruptFileFallsBackToBackup() {
        store.save(SHA, mapOf(0 to 1_000L), totalMs = 1_000L)
        store.save(SHA, mapOf(0 to 2_000L, 1 to 3_000L), totalMs = 5_000L)

        // Corrupt payload built without a literal double-brace token so the
        // repo-wide CI placeholder grep stays clean.
        File(json.dwellDir, "$SHA.json").writeText("{".repeat(2) + "bad", Charsets.UTF_8)

        val loaded = store.load(SHA)
        assertEquals(mapOf(0 to 1_000L), loaded.perPageMs)
        assertEquals(1_000L, loaded.totalMs)
    }

    private companion object {
        const val SHA: String = "6666666666666666666666666666666666666666666666666666666666666666"
    }
}
