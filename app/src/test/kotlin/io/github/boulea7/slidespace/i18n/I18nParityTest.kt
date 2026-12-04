package io.github.boulea7.slidespace.i18n

import io.github.boulea7.slidespace.support.SourceFiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * WP8 i18n收口 contract (task package WP8 acceptance):
 *
 * 1. Source-parsed [SlideCopy] interface members each have exactly one
 *    non-empty string override in `ZhCopy` and one in `EnCopy` (no hard-coded
 *    key list here — the interface is the manifest).
 * 2. Placeholder sets (`{n}`, `{N}`, `{s}`, `{done}`, `{total}`, `{ok}`,
 *    `{bad}`, `{time}`, `{target}`, `{name}`, `{version}` …) match between the
 *    ZH and EN literal of every key, so a translated template never drops or
 *    invents a format token.
 * 3. Every main-source Kotlin file keeps user-visible CJK inside the bilingual
 *    table ([SlideStrings.kt]) or the code-generated original sample content
 *    ([SampleDeckContent.kt]); the scanner is comment/string-aware and reports
 *    zero CJK ideographs inside string literals everywhere else.
 */
class I18nParityTest {

    private val stringsSource: String =
        SourceFiles.readMain("kotlin/io/github/boulea7/slidespace/i18n/SlideStrings.kt")

    @Test
    fun everyInterfaceKeyHasExactlyTwoNonEmptyOverridesAndMatchingPlaceholders() {
        val keys = parseInterfaceKeys(stringsSource)
        assertTrue("SlideCopy must declare the WP8 full key set", keys.size >= 80)

        val zhBlock = extractObjectBlock(stringsSource, "object ZhCopy")
        val enBlock = extractObjectBlock(stringsSource, "object EnCopy")
        assertTrue(zhBlock.isNotBlank())
        assertTrue(enBlock.isNotBlank())

        val placeholder = Regex("""\{([a-zA-Z0-9_]+)\}""")
        val requiredPlaceholders = setOf(
            "n", "N", "s", "done", "total", "ok", "bad",
            "time", "target", "name", "version",
        )
        val seenPlaceholders = mutableSetOf<String>()

        for (key in keys) {
            val zhLiterals = overrideLiterals(zhBlock, key)
            val enLiterals = overrideLiterals(enBlock, key)
            assertEquals("key $key must have exactly one ZH override", 1, zhLiterals.size)
            assertEquals("key $key must have exactly one EN override", 1, enLiterals.size)
            assertTrue("key $key ZH override is empty", zhLiterals.single().isNotBlank())
            assertTrue("key $key EN override is empty", enLiterals.single().isNotBlank())

            val zhTokens = placeholder.findAll(zhLiterals.single()).map { it.groupValues[1] }.toSet()
            val enTokens = placeholder.findAll(enLiterals.single()).map { it.groupValues[1] }.toSet()
            assertEquals(
                "placeholder parity failed for key $key: zh=$zhTokens en=$enTokens",
                zhTokens,
                enTokens,
            )
            seenPlaceholders += zhTokens
        }

        requiredPlaceholders.forEach { token ->
            assertTrue("placeholder {$token} must be used by the copy table", token in seenPlaceholders)
        }
    }

    @Test
    fun noDoubleBracesInCopyTable() {
        val doubleBrace = "{" + "{"
        assertFalse(stringsSource.contains(doubleBrace))
        assertFalse(stringsSource.contains("}}"))
    }

    @Test
    fun noCjkInsideStringLiteralsOutsideTheBilingualTableAndSampleContent() {
        val mainKotlinRoot = File(SourceFiles.mainRoot(), "kotlin")
        val ktFiles = mainKotlinRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .toList()
        assertTrue("main kotlin sources must be discovered", ktFiles.size > 50)

        val violations = mutableListOf<String>()
        for (file in ktFiles) {
            val relative = file.relativeTo(SourceFiles.mainRoot()).path
            if (relative.endsWith("i18n/SlideStrings.kt") ||
                relative.endsWith("sample/SampleDeckContent.kt")
            ) {
                continue
            }
            val hits = CjkLiteralScanner.scan(file.readText(Charsets.UTF_8))
            if (hits.isNotEmpty()) {
                violations += "${file.absolutePath}: ${hits.joinToString { "line ${it.line}:'${it.text}'" }}"
            }
        }
        assertTrue(
            "CJK ideographs inside string literals are only allowed in SlideStrings.kt " +
                "and SampleDeckContent.kt:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    private fun parseInterfaceKeys(source: String): List<String> {
        val start = source.indexOf("interface SlideCopy")
        assertTrue("SlideCopy interface must exist", start >= 0)
        val body = extractBalancedBraces(source, source.indexOf('{', start))
        return Regex("""val\s+(\w+)\s*:\s*String""").findAll(body)
            .map { it.groupValues[1] }
            .toList()
    }

    private fun extractObjectBlock(source: String, marker: String): String {
        val start = source.indexOf(marker)
        assertTrue("$marker must exist", start >= 0)
        return extractBalancedBraces(source, source.indexOf('{', start))
    }

    /** Returns the text inside the first balanced `{...}` starting at [braceStart]. */
    private fun extractBalancedBraces(source: String, braceStart: Int): String {
        assertTrue("brace start must point at '{'", braceStart >= 0 && source[braceStart] == '{')
        var depth = 0
        var i = braceStart
        while (i < source.length) {
            when (source[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return source.substring(braceStart + 1, i)
                }
            }
            i++
        }
        error("unbalanced braces from index $braceStart")
    }

    /**
     * Extracts the string-literal argument(s) of `override val <key> = ...`.
     * The frozen table uses one plain double-quoted literal per key; the regex
     * captures the first literal on the override's statement line.
     */
    private fun overrideLiterals(block: String, key: String): List<String> {
        val pattern = Regex(
            """override\s+val\s+${Regex.escape(key)}\b[^\n=]*=\s*"((?:[^"\\]|\\.)*)"""",
        )
        return pattern.findAll(block).map { it.groupValues[1] }.toList()
    }
}

/**
 * Comment/string-aware scanner that reports CJK ideographs found inside Kotlin
 * string literals. Line comments, block comments, char literals and escaped
 * characters are handled so CJK in documentation comments never counts.
 */
internal object CjkLiteralScanner {

    data class Hit(val line: Int, val text: String)

    private val CJK_IDEOGRAPH = Regex("[\\u3400-\\u4DBF\\u4E00-\\u9FFF\\uF900-\\uFAFF]")

    fun scan(source: String): List<Hit> {
        val hits = mutableListOf<Hit>()
        var line = 1
        var i = 0
        val n = source.length
        // 0 = code, 1 = line comment, 2 = block comment, 3 = string, 4 = char
        var state = 0
        val stringBuffer = StringBuilder()
        var stringStartLine = 1

        fun flushString() {
            val text = stringBuffer.toString()
            CJK_IDEOGRAPH.findAll(text).forEach { match ->
                hits += Hit(stringStartLine, match.value)
            }
            stringBuffer.setLength(0)
        }

        while (i < n) {
            val c = source[i]
            val next = if (i + 1 < n) source[i + 1] else '\u0000'
            if (c == '\n') line++
            when (state) {
                0 -> when {
                    c == '/' && next == '/' -> { state = 1; i += 2; continue }
                    c == '/' && next == '*' -> { state = 2; i += 2; continue }
                    c == '"' -> {
                        // Triple-quoted strings are not used for copy; handle the
                        // common single-line literal and keep scanning until the
                        // closing unescaped quote.
                        state = 3; stringStartLine = line; i++; continue
                    }
                    c == '\'' -> { state = 4; i++; continue }
                    else -> i++
                }

                1 -> {
                    if (c == '\n') state = 0
                    i++
                }

                2 -> {
                    if (c == '*' && next == '/') { state = 0; i += 2; continue }
                    i++
                }

                3 -> when {
                    c == '\\' && i + 1 < n -> {
                        stringBuffer.append(c).append(next)
                        i += 2
                    }
                    c == '"' -> { flushString(); state = 0; i++ }
                    c == '\n' -> {
                        // Unterminated on this line (should not happen in the
                        // frozen table); keep the buffered text and reset.
                        flushString(); state = 0; i++
                    }
                    else -> { stringBuffer.append(c); i++ }
                }

                4 -> {
                    if (c == '\\' && i + 1 < n) { i += 2; continue }
                    if (c == '\'') state = 0
                    i++
                }
            }
        }
        if (state == 3) flushString()
        return hits
    }
}
