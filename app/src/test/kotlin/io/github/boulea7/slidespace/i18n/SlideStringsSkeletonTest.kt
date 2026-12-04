package io.github.boulea7.slidespace.i18n

import io.github.boulea7.slidespace.support.SourceFiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP1 bilingual skeleton contract (S16 base).
 *
 * Source-level: every member declared by [SlideCopy] is overridden with a
 * non-empty string in BOTH the ZH and EN objects (the later I18nParityTest
 * adds placeholder-set parity and the main-source CJK scan).
 *
 * Behavioural: the production [SlideI18n] holder starts in Chinese and
 * switches its language + copyFlow together.
 */
class SlideStringsSkeletonTest {

    private val source: String =
        SourceFiles.readMain("kotlin/io/github/boulea7/slidespace/i18n/SlideStrings.kt")

    private val expectedKeys = listOf(
        "appName",
        "brandTitle",
        "navPresenter",
        "navSettings",
        "languageSwitchToZh",
        "languageSwitchToEn",
        "statusReady",
        "confirm",
        "cancel",
        "close",
        "retry",
        "loading",
        "shellAudienceHint",
        "shellPresenterHint",
    )

    @Test
    fun interfaceDeclaresExactlyTheFrozenSkeletonKeys() {
        val interfaceBody = extractInterfaceBody()
        val declared = Regex("""val\s+(\w+)\s*:\s*String""").findAll(interfaceBody)
            .map { it.groupValues[1] }
            .toList()
        assertEquals(expectedKeys, declared)
    }

    @Test
    fun everyKeyHasNonEmptyOverrideInBothLanguageBlocks() {
        for (key in expectedKeys) {
            val overrides = Regex("""override\s+val\s+$key\b[^\n=]*=\s*"([^"]*)"""")
                .findAll(source)
                .map { it.groupValues[1] }
                .toList()
            assertEquals(
                "key $key must be overridden exactly once in ZH and once in EN (2 blocks)",
                2,
                overrides.size,
            )
            assertTrue("key $key has an empty override", overrides.all { it.isNotBlank() })
        }
    }

    @Test
    fun zhAndEnCopiesAreNonBlankAndDistinctForBrand() {
        assertEquals("空间课件 SlideSpace", ZhCopy.appName)
        assertEquals("SlideSpace", EnCopy.appName)
        assertTrue(ZhCopy.shellAudienceHint.contains("观众窗"))
        assertTrue(EnCopy.shellAudienceHint.contains("Audience window"))
        assertTrue(ZhCopy.shellPresenterHint.contains("演讲者窗"))
        assertTrue(EnCopy.shellPresenterHint.contains("Presenter window"))
        // English skeleton copy must not contain CJK ideographs.
        val cjk = Regex("[\\u4e00-\\u9fff]")
        listOf(
            EnCopy.appName, EnCopy.brandTitle, EnCopy.navPresenter, EnCopy.navSettings,
            EnCopy.languageSwitchToZh, EnCopy.languageSwitchToEn, EnCopy.statusReady,
            EnCopy.confirm, EnCopy.cancel, EnCopy.close, EnCopy.retry, EnCopy.loading,
            EnCopy.shellAudienceHint, EnCopy.shellPresenterHint,
        ).forEach { value ->
            assertFalse("English copy must be ASCII/Latin: $value", cjk.containsMatchIn(value))
        }
    }

    @Test
    fun slideI18nStartsChineseAndSwitchesAtomically() {
        val i18n = SlideI18n()
        assertEquals(AppLanguage.ZH, i18n.language.value)
        assertEquals(ZhCopy, i18n.copyFlow.value)
        assertEquals(ZhCopy, i18n.copy)

        i18n.setLanguage(AppLanguage.EN)
        assertEquals(AppLanguage.EN, i18n.language.value)
        assertEquals(EnCopy, i18n.copyFlow.value)
        assertEquals(EnCopy, i18n.copy)

        i18n.setLanguage(AppLanguage.ZH)
        assertEquals(AppLanguage.ZH, i18n.language.value)
        assertEquals(ZhCopy, i18n.copyFlow.value)
    }

    @Test
    fun stringsFileContainsNoTemplatePlaceholders() {
        // Build the double-brace token without spelling it literally so this
        // test source itself stays clean under the repo-wide placeholder grep.
        val doubleBrace = "{" + "{"
        assertFalse(source.contains(doubleBrace))
        assertFalse(source.contains("}}"))
    }

    private fun extractInterfaceBody(): String {
        val start = source.indexOf("interface SlideCopy")
        assertTrue("SlideCopy interface must exist", start >= 0)
        val braceStart = source.indexOf('{', start)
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
        error("unbalanced SlideCopy interface braces")
    }
}
