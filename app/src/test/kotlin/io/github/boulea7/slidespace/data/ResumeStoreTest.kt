package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.domain.FakeClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** ResumeStore round-trip and out-of-range/corrupt rejection tests (SPEC 5.8/S12). */
class ResumeStoreTest {

    @get:Rule
    val tempFolder: TemporaryFolder = TemporaryFolder()

    private val clock = FakeClock(nowNanos = 0L, nowMillis = FIXED_EPOCH_MS)
    private lateinit var json: JsonAtomicStore
    private lateinit var store: ResumeStore

    @Before
    fun setUp() {
        json = JsonAtomicStore(tempFolder.newFolder("resume-root"), clock)
        json.ensureLayout()
        store = ResumeStore(json)
    }

    @Test
    fun roundTripsPageIndexAndTimestamp() {
        store.save(SHA, index = 5, epochMs = FIXED_EPOCH_MS)

        assertEquals(5, store.load(SHA))
        val detailed = store.loadDetailed(SHA)
        assertEquals(5, detailed?.pageIndex)
        assertEquals(FIXED_EPOCH_MS, detailed?.updatedAtEpochMs)

        val raw = File(json.resumeDir, "$SHA.json").readText(Charsets.UTF_8)
        org.json.JSONObject(raw).let { root ->
            assertEquals(1, root.getInt("schemaVersion"))
            assertEquals(5, root.getInt("pageIndex"))
            assertEquals(FIXED_EPOCH_MS, root.getLong("updatedAtEpochMs"))
        }
    }

    @Test
    fun outOfRangeIndexRejectedWhenPageCountKnown() {
        store.save(SHA, index = 9, epochMs = FIXED_EPOCH_MS)

        // Without a page-count bound the stored index is returned (controller
        // validates against the live deck); with the deck page count it is null.
        assertEquals(9, store.load(SHA))
        assertNull(store.load(SHA, pageCount = 5)) // 9 >= 5 -> out of range
        assertEquals(9, store.load(SHA, pageCount = 10)) // 9 < 10 -> valid
    }

    @Test
    fun negativeIndexRejected() {
        File(json.resumeDir, "$SHA.json").writeText(
            """{"schemaVersion":1,"pageIndex":-1,"updatedAtEpochMs":1}""",
            Charsets.UTF_8,
        )
        assertNull(store.load(SHA))
    }

    @Test
    fun corruptOrWrongSchemaReturnsNullAndQuarantines() {
        File(json.resumeDir, "$SHA.json").writeText("not-json", Charsets.UTF_8)
        assertNull(store.load(SHA))
        assertTrue(File(json.resumeDir, "$SHA.json.corrupt-$FIXED_EPOCH_MS").isFile)

        // Wrong schema is parseable JSON but rejected as null (not quarantined
        // by the atomic layer; the store treats it as no resume).
        File(json.resumeDir, "$OTHER.json").writeText(
            """{"schemaVersion":99,"pageIndex":2}""",
            Charsets.UTF_8,
        )
        assertNull(store.load(OTHER))
    }

    @Test
    fun missingRecordReturnsNull() {
        assertNull(store.load("absent"))
    }

    private companion object {
        const val SHA: String = "4444444444444444444444444444444444444444444444444444444444444444"
        const val OTHER: String = "5555555555555555555555555555555555555555555555555555555555555555"
        const val FIXED_EPOCH_MS: Long = 1_700_000_000_000L
    }
}
