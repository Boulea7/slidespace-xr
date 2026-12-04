package io.github.boulea7.slidespace.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * JVM contract for [SlidespaceDataClear] (WP6 assembly glue, SPEC 8.3).
 * Machine-independent TemporaryFolder; verifies per-deck deletion removes
 * only that hash's copies and JSON families (including .bak/.corrupt) and
 * clearAll wipes the root and rebuilds the five kind directories.
 */
class SlidespaceDataClearTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val shaA = "a".repeat(64)
    private val shaB = "b".repeat(64)

    @Test
    fun deleteDeckDataRemovesOnlyThatHashCopiesAndJsonFamilies() {
        val root = folder.root
        val clearer = SlidespaceDataClear(root)

        // Deck A canonical PDF + a multi-image group dir.
        File(root, "decks").mkdirs()
        File(root, "decks/$shaA.pdf").writeBytes(ByteArray(10) { 1 })
        File(root, "decks/$shaA").mkdirs()
        File(root, "decks/$shaA/0001_x.jpg").writeBytes(ByteArray(4) { 2 })
        File(root, "decks/$shaB.pdf").writeBytes(ByteArray(10) { 3 })

        // Four JSON kinds for A with backup/quarantine siblings, plus B rows.
        listOf("notes", "bookmarks", "resume", "dwell").forEach { kind ->
            File(root, kind).mkdirs()
            File(root, "$kind/$shaA.json").writeText("{}")
            File(root, "$kind/$shaA.json.bak").writeText("{}")
            File(root, "$kind/$shaA.json.corrupt-123").writeText("bad")
            File(root, "$kind/$shaB.json").writeText("{}")
        }
        File(root, "decks-index.json").writeText("[]")

        clearer.deleteDeckData(shaA)

        // A copies and group gone.
        assertFalse(File(root, "decks/$shaA.pdf").exists())
        assertFalse(File(root, "decks/$shaA").exists())
        // B untouched.
        assertTrue(File(root, "decks/$shaB.pdf").exists())
        assertTrue(File(root, "decks-index.json").exists())
        // A JSON families gone in every kind; B rows remain.
        listOf("notes", "bookmarks", "resume", "dwell").forEach { kind ->
            assertFalse(File(root, "$kind/$shaA.json").exists())
            assertFalse(File(root, "$kind/$shaA.json.bak").exists())
            assertFalse(File(root, "$kind/$shaA.json.corrupt-123").exists())
            assertTrue(File(root, "$kind/$shaB.json").exists())
        }
    }

    @Test
    fun clearAllDeletesRootAndRebuildsKindDirectories() {
        val root = folder.root
        val clearer = SlidespaceDataClear(root)
        File(root, "decks").mkdirs()
        File(root, "decks/$shaA.pdf").writeBytes(ByteArray(8))
        File(root, "notes").mkdirs()
        File(root, "notes/$shaA.json").writeText("{}")
        File(root, "decks-index.json").writeText("[]")

        clearer.clearAll()

        assertTrue("root must exist after rebuild", root.isDirectory)
        listOf("decks", "notes", "bookmarks", "resume", "dwell").forEach { dir ->
            assertTrue("kind dir rebuilt: $dir", File(root, dir).isDirectory)
        }
        assertFalse(File(root, "decks-index.json").exists())
        assertEquals(0, File(root, "decks").listFiles()?.size ?: 0)
    }
}
