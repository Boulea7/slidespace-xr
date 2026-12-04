package io.github.boulea7.slidespace.domain

import io.github.boulea7.slidespace.support.SourceFiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Architecture guard (SPEC 5.2 / 5.3 / 5.10): every Kotlin file under the
 * pure domain kernel directory must stay free of Android imports so the kernel
 * compiles and runs on the plain JVM. The seven frozen WP2 files must all
 * exist (a missing directory must fail loudly instead of passing vacuously).
 */
class DomainPurityTest {

    private val requiredFiles = listOf(
        "Clock.kt",
        "DeckKind.kt",
        "SlideDeck.kt",
        "NormalizedPoint.kt",
        "PointerMath.kt",
        "NaturalOrder.kt",
        "DwellTimer.kt",
    )

    @Test
    fun allSevenRequiredDomainFilesExist() {
        val dir = SourceFiles.domainDir()
        assertTrue("domain directory must exist: ${dir.absolutePath}", dir.isDirectory)

        requiredFiles.forEach { name ->
            val file = File(dir, name)
            assertTrue("required domain file missing: $name (${file.absolutePath})", file.isFile)
            assertTrue("required domain file must not be empty: $name", file.length() > 0L)
        }
    }

    @Test
    fun noDomainFileImportsAndroid() {
        val dir = SourceFiles.domainDir()
        assertTrue("domain directory must exist: ${dir.absolutePath}", dir.isDirectory)

        val kotlinFiles = dir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .toList()
        assertTrue("domain directory must contain at least one Kotlin file", kotlinFiles.isNotEmpty())

        val androidImport = Regex("""^\s*import\s+android(\.|\s|$)""")
        kotlinFiles.forEach { file ->
            file.readLines(Charsets.UTF_8).forEachIndexed { lineNumber, line ->
                val trimmed = line.trim()
                assertFalse(
                    "${file.name}:${lineNumber + 1} introduces an Android import, " +
                        "which breaks the pure-JVM domain kernel: $line",
                    androidImport.matches(line) || trimmed.startsWith("import android."),
                )
            }
        }
    }

    @Test
    fun domainKernelUsesOnlyKotlinStdlibImports() {
        val dir = SourceFiles.domainDir()
        val kotlinFiles = dir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .toList()

        val importLines = kotlinFiles.flatMap { file ->
            file.readLines(Charsets.UTF_8)
                .map { it.trim() }
                .filter { it.startsWith("import ") }
                .map { it.removePrefix("import ").trim() }
        }
        // The WP2 kernel only needs kotlin.math; no third-party or platform
        // imports are allowed in the domain package.
        importLines.forEach { imported ->
            assertTrue(
                "unexpected domain import: $imported",
                imported.startsWith("kotlin."),
            )
        }
        assertEquals(
            "the seven frozen files plus no extras are expected in WP2",
            7,
            kotlinFiles.size,
        )
    }
}
