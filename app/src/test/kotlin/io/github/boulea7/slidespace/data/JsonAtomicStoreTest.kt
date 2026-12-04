package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.domain.FakeClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * WP4 atomic persistence discipline tests (SPEC 5.8 / task WP4).
 * Uses a real [TemporaryFolder] and a fixed [FakeClock] so quarantine names
 * and timestamps are deterministic; no machine paths or git state asserted.
 */
class JsonAtomicStoreTest {

    @get:Rule
    val tempFolder: TemporaryFolder = TemporaryFolder()

    private val clock = FakeClock(nowNanos = 0L, nowMillis = FIXED_EPOCH_MS)
    private lateinit var root: File
    private lateinit var store: JsonAtomicStore

    @Before
    fun setUp() {
        root = tempFolder.newFolder("slidespace-root")
        store = JsonAtomicStore(root, clock)
        store.ensureLayout()
    }

    @Test
    fun roundTripWritesAndReadsJson() {
        val payload = """{"schemaVersion":1,"note":"hello"}"""

        store.writeAtomic(store.notesDir, SHA, payload)

        assertEquals(payload, store.readWithRecovery(store.notesDir, SHA))
        assertTrue(File(store.notesDir, "$SHA.json").isFile)
    }

    @Test
    fun writeLeavesNoTmpFileAndKeepsPreviousMainAsBak() {
        val first = """{"schemaVersion":1,"v":1}"""
        val second = """{"schemaVersion":1,"v":2}"""

        store.writeAtomic(store.notesDir, SHA, first)
        store.writeAtomic(store.notesDir, SHA, second)

        val leftovers = store.notesDir.listFiles { file -> file.name.endsWith(".tmp") }
        assertTrue("no .tmp files may remain", leftovers == null || leftovers.isEmpty())

        val main = File(store.notesDir, "$SHA.json")
        val bak = File(store.notesDir, "$SHA.json.bak")
        assertEquals(second, main.readText(Charsets.UTF_8))
        assertEquals(first, bak.readText(Charsets.UTF_8))
    }

    @Test
    fun truncatedMainFallsBackToBak() {
        val first = """{"schemaVersion":1,"marker":"backup-content"}"""
        val second = """{"schemaVersion":1,"marker":"current-content"}"""
        store.writeAtomic(store.notesDir, SHA, first)
        store.writeAtomic(store.notesDir, SHA, second)

        // Truncate the main file mid-JSON (simulates a torn write / corruption).
        val main = File(store.notesDir, "$SHA.json")
        main.writeText("""{"schemaVersion":1,"marker":"torn""", Charsets.UTF_8)

        val recovered = store.readWithRecovery(store.notesDir, SHA)
        assertNotNull(recovered)
        assertTrue(recovered!!.contains("backup-content"))
        assertFalse(recovered.contains("current-content"))

        val detailed = store.readWithRecoveryDetailed(store.notesDir, SHA)
        assertEquals(RecoveryOutcome.BACKUP, detailed?.outcome)
    }

    @Test
    fun bothCopiesCorruptQuarantinesAndReturnsNull() {
        val main = File(store.notesDir, "$SHA.json")
        val bak = File(store.notesDir, "$SHA.json.bak")
        main.writeText("this is not json at all", Charsets.UTF_8)
        // Build the corrupt marker without a literal double-brace token so the
        // repo-wide CI placeholder grep stays clean.
        bak.writeText("also broken " + "{".repeat(3), Charsets.UTF_8)

        val result = store.readWithRecovery(store.notesDir, SHA)

        assertNull(result)
        val quarantine = File(store.notesDir, "$SHA.json.corrupt-$FIXED_EPOCH_MS")
        assertTrue("main must be isolated as $quarantine", quarantine.isFile)
        assertFalse("corrupt main must be renamed away", main.isFile)
        assertTrue(
            "backup must also be isolated",
            File(store.notesDir, "$SHA.json.bak.corrupt-$FIXED_EPOCH_MS").isFile,
        )
    }

    @Test
    fun missingFilesReturnNullWithoutQuarantine() {
        assertNull(store.readWithRecovery(store.resumeDir, "never-written"))
        assertNull(store.readRawWithRecovery(File(root, "settings.json")))
        assertTrue(store.resumeDir.listFiles()?.isEmpty() ?: true)
    }

    @Test
    fun clearAllDeletesContentsAndRebuildsEmptyKindDirectories() {
        // Populate every directory plus a root-level file.
        File(root, "settings.json").writeText("{}", Charsets.UTF_8)
        File(root, "decks-index.json").writeText("[]", Charsets.UTF_8)
        File(store.decksDir, "$SHA.pdf").writeBytes(ByteArray(16))
        File(store.decksDir, SHA).mkdirs()
        File(File(store.decksDir, SHA), "0001.jpg").writeBytes(ByteArray(8))
        store.writeAtomic(store.notesDir, SHA, """{"schemaVersion":1}""")
        store.writeAtomic(store.bookmarksDir, SHA, """{"schemaVersion":1}""")
        store.writeAtomic(store.resumeDir, SHA, """{"schemaVersion":1}""")
        store.writeAtomic(store.dwellDir, SHA, """{"schemaVersion":1}""")

        store.clearAllSlidespace()

        assertTrue(root.isDirectory)
        listOf(
            store.decksDir,
            store.notesDir,
            store.bookmarksDir,
            store.resumeDir,
            store.dwellDir,
        ).forEach { dir ->
            assertTrue("${dir.name} must exist after clear", dir.isDirectory)
            assertEquals("${dir.name} must be empty", 0, dir.listFiles()?.size ?: 0)
        }
        assertFalse(File(root, "settings.json").exists())
        assertFalse(File(root, "decks-index.json").exists())
    }

    @Test
    fun deleteDeckDataRemovesCopiesAndAllFourJsonKinds() {
        File(store.decksDir, "$SHA.pdf").writeBytes(ByteArray(32))
        File(store.decksDir, "$SHA.jpg").writeBytes(ByteArray(16))
        File(store.decksDir, SHA).mkdirs()
        File(File(store.decksDir, SHA), "0001.jpg").writeBytes(ByteArray(8))
        File(store.notesDir, "$SHA.json").writeText("{}")
        File(store.notesDir, "$SHA.json.bak").writeText("{}")
        File(store.bookmarksDir, "$SHA.json").writeText("{}")
        File(store.resumeDir, "$SHA.json").writeText("{}")
        File(store.dwellDir, "$SHA.json").writeText("{}")
        // A different deck's data must survive.
        File(store.notesDir, "$OTHER_SHA.json").writeText("{}")
        File(store.decksDir, "$OTHER_SHA.pdf").writeBytes(ByteArray(4))

        store.deleteDeckData(SHA)

        assertFalse(File(store.decksDir, "$SHA.pdf").exists())
        assertFalse(File(store.decksDir, "$SHA.jpg").exists())
        assertFalse(File(store.decksDir, SHA).exists())
        assertFalse(File(store.notesDir, "$SHA.json").exists())
        assertFalse(File(store.notesDir, "$SHA.json.bak").exists())
        assertFalse(File(store.bookmarksDir, "$SHA.json").exists())
        assertFalse(File(store.resumeDir, "$SHA.json").exists())
        assertFalse(File(store.dwellDir, "$SHA.json").exists())
        assertTrue(File(store.notesDir, "$OTHER_SHA.json").exists())
        assertTrue(File(store.decksDir, "$OTHER_SHA.pdf").exists())
    }

    private companion object {
        const val SHA: String = "9f2c7a1e4b6d0e112233445566778899aabbccddeeff001122334455667788"
        const val OTHER_SHA: String = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
        const val FIXED_EPOCH_MS: Long = 1_700_000_000_000L
    }
}
