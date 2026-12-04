package io.github.boulea7.slidespace.platform

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * JVM tests for the WP7 storage bootstrap probe. Uses a fresh temporary
 * directory and a file-as-root failure case; no machine paths or identity
 * assumptions.
 */
class AppBootstrapTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun ensureDataLayoutCreatesRootAndKindDirsAndWriteProbe() {
        val root = File(tempFolder.root, "slidespace")
        val result = AppBootstrap.ensureDataLayout(root)
        assertTrue("layout probe must succeed: ${result.exceptionOrNull()}", result.isSuccess)
        assertTrue(root.isDirectory)
        listOf("decks", "notes", "bookmarks", "resume", "dwell").forEach { kind ->
            assertTrue("kind dir missing: $kind", File(root, kind).isDirectory)
        }
        // The probe file must be cleaned up.
        assertTrue(root.listFiles().orEmpty().none { it.name.startsWith(".write-probe-") })
    }

    @Test
    fun ensureDataLayoutIsIdempotent() {
        val root = File(tempFolder.root, "slidespace")
        assertTrue(AppBootstrap.ensureDataLayout(root).isSuccess)
        assertTrue(AppBootstrap.ensureDataLayout(root).isSuccess)
    }

    @Test
    fun ensureDataLayoutFailsWhenRootIsAnExistingFile() {
        val blocker = tempFolder.newFile("not-a-directory")
        val result = AppBootstrap.ensureDataLayout(blocker)
        assertFalse("a file used as the data root must fail the probe", result.isSuccess)
    }
}
