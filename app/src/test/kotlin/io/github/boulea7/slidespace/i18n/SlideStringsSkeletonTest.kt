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
        // WP5 import table.
        "openPdf",
        "importProgress",
        "pdfOpenFailed",
        "importReportTitle",
        "importReportClose",
        "importPartial",
        // WP7 W1 home / canvas / controls / resume / error table.
        "homeEmptyTitle",
        "homeOpenSample",
        "samplePreparing",
        "guideBar",
        "guideDismiss",
        "navPresenterWindow",
        "languageSwitchTargetEn",
        "languageSwitchTargetZh",
        "pageIndicator",
        "prevPage",
        "nextPage",
        "firstPage",
        "lastPage",
        "laserTool",
        "spotlightTool",
        "canvasPrevA11y",
        "canvasNextA11y",
        "resumePrompt",
        "resumeConfirm",
        "resumeFromStart",
        "pageRenderFailed",
        "storageUnwritable",
        "notesCorruptRecovered",
        "importFailed",
        "deckNotFound",
        // WP8 presenter / settings / legal table.
        "presenterTitle",
        "presenterClose",
        "notesPlaceholder",
        "notesSaving",
        "notesSaved",
        "notesEditorA11y",
        "timerTarget",
        "timerOvertime",
        "timerPause",
        "timerResume",
        "timerReset",
        "timerA11y",
        "nextPageThumb",
        "thumbLoading",
        "thumbFailed",
        "thumbStripA11y",
        "settingsTitle",
        "settingsLanguage",
        "settingsDisplay",
        "settingsLaserColor",
        "laserColorCyan",
        "laserColorRed",
        "laserColorAmber",
        "settingsSpotRadius",
        "settingsTimerTarget",
        "settingsTextScale",
        "textScaleStandard",
        "textScaleLarge",
        "textScaleXlarge",
        "settingsHighContrast",
        "settingsReduceMotion",
        "settingsHaptics",
        "settingsClearData",
        "clearDataConfirm",
        "about",
        "aboutVersion",
        "aboutLicense",
        "aboutPrivacy",
        "aboutThirdParty",
        "aboutRepo",
        "legalBack",
        "settingsLanguageHint",
        // S10 blank veil table (order matches the SlideCopy interface).
        "blankVeilToggle",
        "blankVeilOnHint",
        "veilRisk",
        "veilRiskAck",
        // S11 bookmarks table (order matches the SlideCopy interface).
        "bookmarkToggle",
        "bookmarkPanelTitle",
        "bookmarkPanelEmpty",
        "bookmarkMarked",
        "bookmarkRowLabel",
        "deleteBookmarkA11y",
        // S13 recent-library home / GoHome / delete-deck confirm table.
        "navHome",
        "homeHasDecksTitle",
        "homeLibraryHeading",
        "deckMeta",
        "deleteDeckA11y",
        "deleteDeckConfirm",
        "timeJustNow",
        "timeMinutesAgo",
        "timeHoursAgo",
        "timeDaysAgo",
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
            EnCopy.openPdf, EnCopy.importProgress, EnCopy.pdfOpenFailed,
            EnCopy.importReportTitle, EnCopy.importReportClose, EnCopy.importPartial,
        ).forEach { value ->
            assertFalse("English copy must be ASCII/Latin: $value", cjk.containsMatchIn(value))
        }
    }

    @Test
    fun wp5ImportKeysShipExactBilingualCopyAndMatchingPlaceholders() {
        // Exact frozen WP5 copy (task card contract).
        assertEquals("打开 PDF 课件", ZhCopy.openPdf)
        assertEquals("Open PDF deck", EnCopy.openPdf)
        assertEquals("正在复制课件 {done}/{total}…", ZhCopy.importProgress)
        assertEquals("Copying deck {done}/{total}…", EnCopy.importProgress)
        assertEquals(
            "无法打开这个 PDF，文件可能已损坏或受密码保护；请重新导出为普通 PDF 后重试",
            ZhCopy.pdfOpenFailed,
        )
        assertEquals(
            "Cannot open this PDF; it may be corrupt or encrypted. Re-export it as a standard PDF and try again",
            EnCopy.pdfOpenFailed,
        )
        assertEquals("导入报告", ZhCopy.importReportTitle)
        assertEquals("Import report", EnCopy.importReportTitle)
        assertEquals("关闭", ZhCopy.importReportClose)
        assertEquals("Close", EnCopy.importReportClose)
        assertEquals("已导入 {ok} 页，{bad} 个文件无法读取，可查看导入报告", ZhCopy.importPartial)
        assertEquals(
            "Imported {ok} pages; {bad} files unreadable — import report available",
            EnCopy.importPartial,
        )

        // Placeholder sets must match across locales for every templated key.
        val placeholder = Regex("""\{([a-zA-Z0-9_]+)\}""")
        listOf(
            ZhCopy.importProgress to EnCopy.importProgress,
            ZhCopy.importPartial to EnCopy.importPartial,
        ).forEach { (zh, en) ->
            assertEquals(
                "placeholder parity for $zh",
                placeholder.findAll(zh).map { it.groupValues[1] }.toSet(),
                placeholder.findAll(en).map { it.groupValues[1] }.toSet(),
            )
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
