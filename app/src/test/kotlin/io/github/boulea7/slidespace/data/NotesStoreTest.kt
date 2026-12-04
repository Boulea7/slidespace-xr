package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.domain.FakeClock
import io.github.boulea7.slidespace.support.ManualDebouncer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * NotesStore codec + debounce + recovery tests (SPEC 5.8 / WP4).
 * Deterministic clock and manual debouncer; concrete file contents and write
 * counts are asserted.
 */
class NotesStoreTest {

    @get:Rule
    val tempFolder: TemporaryFolder = TemporaryFolder()

    private val clock = FakeClock(nowNanos = 0L, nowMillis = FIXED_EPOCH_MS)
    private val debouncer = ManualDebouncer()
    private lateinit var json: JsonAtomicStore
    private lateinit var store: NotesStore

    @Before
    fun setUp() {
        json = JsonAtomicStore(tempFolder.newFolder("notes-root"), clock)
        json.ensureLayout()
        store = NotesStore(json, clock, debouncer)
    }

    @Test
    fun multiPageNotesRoundTrip() {
        store.saveDebounced(SHA, 0, "开场三句")
        store.saveDebounced(SHA, 3, "激光演示页")
        store.saveDebounced(SHA, 7, "Q&A 预案")
        debouncer.flushAll()

        val loaded = store.load(SHA)
        assertEquals(3, loaded.size)
        assertEquals("开场三句", loaded[0])
        assertEquals("激光演示页", loaded[3])
        assertEquals("Q&A 预案", loaded[7])

        val raw = File(json.notesDir, "$SHA.json").readText(Charsets.UTF_8)
        val root = JSONObject(raw)
        assertEquals(1, root.getInt("schemaVersion"))
        assertEquals(SHA, root.getString("deckSha256"))
        assertEquals(FIXED_EPOCH_MS, root.getLong("updatedAtEpochMs"))
        val notes = root.getJSONObject("notes")
        assertEquals(3, notes.length())
        assertEquals("开场三句", notes.getString("0"))
    }

    @Test
    fun emptyPagesAreNotStored() {
        store.saveDebounced(SHA, 0, "keep")
        store.saveDebounced(SHA, 1, "")
        store.saveDebounced(SHA, 2, "also keep")
        debouncer.flushAll()

        val raw = File(json.notesDir, "$SHA.json").readText(Charsets.UTF_8)
        val notes = JSONObject(raw).getJSONObject("notes")
        assertEquals(2, notes.length())
        assertTrue(notes.has("0"))
        assertTrue(notes.has("2"))
        assertFalse(notes.has("1"))
        assertEquals(mapOf(0 to "keep", 2 to "also keep"), store.load(SHA))
    }

    @Test
    fun tenDebouncedSavesCoalesceToSingleWrite() {
        repeat(10) { i ->
            store.saveDebounced(SHA, i % 3, "draft-$i")
        }

        // Nothing is written until the debounced action drains.
        assertEquals(0, store.writeCount)
        assertFalse(File(json.notesDir, "$SHA.json").exists())

        debouncer.flushAll()

        assertEquals(1, store.writeCount)
        assertTrue(File(json.notesDir, "$SHA.json").isFile)
        // Coalescing keeps the latest text per page: page = i % 3, so the
        // last writers are i=9 -> page 0 (draft-9), i=7 -> page 1 (draft-7),
        // i=8 -> page 2 (draft-8).
        val loaded = store.load(SHA)
        assertEquals("draft-9", loaded[0])
        assertEquals("draft-7", loaded[1])
        assertEquals("draft-8", loaded[2])
    }

    @Test
    fun flushWritesImmediately() {
        store.saveDebounced(SHA, 0, "immediate")
        store.saveDebounced(SHA, 1, "also immediate")

        store.flush()

        assertEquals(1, store.writeCount)
        assertEquals(mapOf(0 to "immediate", 1 to "also immediate"), store.load(SHA))
    }

    @Test
    fun backupRecoveryReturnsRecoveredFlagAndBackupContent() {
        // First write creates the main file; second write moves the first to .bak.
        store.saveDebounced(SHA, 0, "backup-note")
        debouncer.flushAll()
        store.saveDebounced(SHA, 0, "current-note")
        debouncer.flushAll()

        val bak = File(json.notesDir, "$SHA.json.bak")
        assertTrue(bak.isFile)
        assertTrue(bak.readText(Charsets.UTF_8).contains("backup-note"))

        // Tear the main file; recovery must read the .bak.
        File(json.notesDir, "$SHA.json").writeText("""{"schemaVersion":1,"notes":{torn""")

        val result = store.loadDetailed(SHA)
        assertTrue("expected backup recovery flag", result.recoveredFromBackup)
        assertFalse(result.quarantined)
        assertEquals("backup-note", result.notes[0])
    }

    @Test
    fun doubleCorruptReturnsEmptyAndQuarantinedFlag() {
        File(json.notesDir, "$SHA.json").writeText("garbage-main")
        File(json.notesDir, "$SHA.json.bak").writeText("garbage-bak")

        val result = store.loadDetailed(SHA)

        assertTrue(result.notes.isEmpty())
        assertTrue(result.quarantined)
        assertFalse(result.recoveredFromBackup)
        assertTrue(
            File(json.notesDir, "$SHA.json.corrupt-$FIXED_EPOCH_MS").isFile,
        )
    }

    @Test
    fun differentDecksKeepSeparateFiles() {
        store.saveDebounced(SHA, 0, "deck-a")
        store.saveDebounced(OTHER_SHA, 0, "deck-b")
        debouncer.flushAll()

        assertEquals("deck-a", store.load(SHA)[0])
        assertEquals("deck-b", store.load(OTHER_SHA)[0])
        assertEquals(2, store.writeCount)
    }

    private companion object {
        const val SHA: String = "1111111111111111111111111111111111111111111111111111111111111111"
        const val OTHER_SHA: String = "2222222222222222222222222222222222222222222222222222222222222222"
        const val FIXED_EPOCH_MS: Long = 1_700_000_000_000L
    }
}
