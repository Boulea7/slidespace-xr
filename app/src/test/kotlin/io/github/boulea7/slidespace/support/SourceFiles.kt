package io.github.boulea7.slidespace.support

import java.io.File

/**
 * Resolves files under `app/src/main` from JVM unit tests regardless of the
 * Gradle test working directory (the Android unit-test task runs with the
 * module dir as cwd; some runners / the recordStoreScreens task use the
 * project root).
 */
object SourceFiles {

    private val mainRootCandidates: List<File> = listOf(
        File("src/main"),
        File("../app/src/main"),
        File(System.getProperty("user.dir"), "src/main"),
        File(System.getProperty("user.dir"), "app/src/main"),
    )

    /** Returns the first existing `app/src/main` directory candidate. */
    fun mainRoot(): File =
        mainRootCandidates.firstOrNull { it.isDirectory }
            ?: error(
                "app/src/main not found; user.dir=${System.getProperty("user.dir")}; " +
                    "candidates=${mainRootCandidates.map { it.absolutePath }}",
            )

    /** Reads a file relative to `app/src/main` (e.g. `AndroidManifest.xml`). */
    fun readMain(relative: String): String =
        File(mainRoot(), relative).readText(Charsets.UTF_8)

    /** Absolute path to a main source file. */
    fun mainFile(relative: String): File = File(mainRoot(), relative)

    /**
     * Absolute path to the pure-Kotlin domain directory. The Gradle Test tasks
     * pass `-Dslidespace.domain.dir` as an absolute path; fall back to the
     * source tree for IDE runs.
     */
    fun domainDir(): File {
        System.getProperty("slidespace.domain.dir")?.takeIf { it.isNotBlank() }?.let {
            val dir = File(it)
            if (dir.isDirectory) return dir
        }
        return mainFile("kotlin/io/github/boulea7/slidespace/domain")
    }
}
