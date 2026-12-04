package io.github.boulea7.slidespace.sample

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

/**
 * JVM contract for the pure-Kotlin original sample content (S18, task WP6).
 *
 * Locks: 10-12 pages with continuous 0-based indices; every page has non-blank
 * bilingual titles and at least one bullet in each language; laser points are
 * finite and within [0,1] with at least one demonstration page; the content
 * SHA-256 is stable and matches an independent digest of the canonical text;
 * and zero clean-room / third-party IP terms appear in the shipped content.
 *
 * The competitor vocabulary below is assembled from fragments so this test
 * source itself never contains the contiguous banned tokens scanned by
 * `scripts/check-ip-gate.sh` (which scans tracked test files too).
 */
class SampleDeckContentTest {

    @Test
    fun hasElevenContinuousPages() {
        val pages = SampleDeckContent.pages
        assertTrue("sample must have 10..12 pages, got ${pages.size}", pages.size in 10..12)
        assertEquals(SampleDeckContent.PAGE_COUNT, pages.size)
        pages.forEachIndexed { expectedIndex, page ->
            assertEquals("page index must be continuous", expectedIndex, page.index)
        }
    }

    @Test
    fun everyPageHasBilingualTitlesAndAtLeastOneBullet() {
        SampleDeckContent.pages.forEach { page ->
            assertTrue("page ${page.index} zh title blank", page.titleZh.isNotBlank())
            assertTrue("page ${page.index} en title blank", page.titleEn.isNotBlank())
            assertTrue("page ${page.index} zh title must be Chinese", page.titleZh.containsCjk())
            assertTrue("page ${page.index} en title must be Latin", !page.titleEn.containsCjk())

            assertTrue("page ${page.index} needs >=1 zh bullet", page.bulletsZh.isNotEmpty())
            assertTrue("page ${page.index} needs >=1 en bullet", page.bulletsEn.isNotEmpty())
            page.bulletsZh.forEach { bullet ->
                assertTrue("page ${page.index} zh bullet blank: $bullet", bullet.isNotBlank())
                assertTrue("page ${page.index} zh bullet should contain CJK", bullet.containsCjk())
            }
            page.bulletsEn.forEach { bullet ->
                assertTrue("page ${page.index} en bullet blank: $bullet", bullet.isNotBlank())
                assertTrue("page ${page.index} en bullet should be Latin", !bullet.containsCjk())
            }
            assertNotNull("page ${page.index} must carry a diagram kind", page.diagram)
        }
    }

    @Test
    fun laserCoordinatesAreValidAndDemonstrated() {
        val laserPages = SampleDeckContent.pages.filter { it.laserPoint != null }
        assertTrue("at least one laser-coordinate demo page required", laserPages.isNotEmpty())
        laserPages.forEach { page ->
            val point = page.laserPoint!!
            assertTrue("laser x in 0..1: $point", point.x in 0.0..1.0)
            assertTrue("laser y in 0..1: $point", point.y in 0.0..1.0)
        }
        val gridPage = SampleDeckContent.pages.first { it.diagram == SampleDiagram.LASER_GRID }
        assertNotNull(gridPage.laserPoint)
        assertEquals(0.62, gridPage.laserPoint!!.x, 1e-9)
        assertEquals(0.42, gridPage.laserPoint!!.y, 1e-9)
    }

    @Test
    fun sampleNamesAreFrozenBilingual() {
        assertEquals("10 分钟学会空间课件", SampleDeckContent.SAMPLE_NAME_ZH)
        assertEquals("10-Minute Spatial Slides", SampleDeckContent.SAMPLE_NAME_EN)
        assertEquals(960, SampleDeckContent.PAGE_WIDTH_PT)
        assertEquals(540, SampleDeckContent.PAGE_HEIGHT_PT)
    }

    @Test
    fun contentSha256IsStableAndMatchesIndependentDigest() {
        val first = SampleDeckContent.contentSha256
        val second = SampleDeckContent.contentSha256
        assertEquals(first, second)
        assertTrue("sha must be 64 lowercase hex chars: $first", first.matches(Regex("[0-9a-f]{64}")))

        // Independent digest of the same canonical serialization.
        val independent = sha256Hex(SampleDeckContent.canonicalContentText().toByteArray(Charsets.UTF_8))
        assertEquals(independent, first)

        // The canonical text is itself stable across calls.
        assertEquals(SampleDeckContent.canonicalContentText(), SampleDeckContent.canonicalContentText())
    }

    @Test
    fun contentContainsNoCompetitorNamesStoreIdsOrThirdPartyIpTerms() {
        val allContent = buildString {
            append(SampleDeckContent.SAMPLE_NAME_ZH).append('\n')
            append(SampleDeckContent.SAMPLE_NAME_EN).append('\n')
            SampleDeckContent.pages.forEach { page ->
                append(page.titleZh).append('\n')
                append(page.titleEn).append('\n')
                page.bulletsZh.forEach { append(it).append('\n') }
                page.bulletsEn.forEach { append(it).append('\n') }
            }
        }

        bannedTerms().forEach { term ->
            assertFalse(
                "sample content must not contain banned IP/competitor term: $term",
                allContent.contains(term, ignoreCase = true),
            )
        }
    }

    @Test
    fun contentDoesNotPromoteP1OnlyFeatures() {
        // P1 entries must not be advertised in the P0 sample tour.
        val allContent = SampleDeckContent.pages.joinToString("\n") { page ->
            page.titleZh + page.titleEn + page.bulletsZh.joinToString() + page.bulletsEn.joinToString()
        }
        // The P1 feature words below are assembled as fragments so this test
        // source stays free of the literal feature-entry vocabulary it guards.
        listOf(
            "图片" + "幻灯片",
            "文件夹" + "导入",
            "白纱" + "遮屏",
            "三步" + "引导",
            "字幕" + "条",
        ).forEach { forbidden ->
            assertFalse("P1-only entry must not be promoted: $forbidden", allContent.contains(forbidden))
        }
    }

    private fun String.containsCjk(): Boolean = Regex("[\\u4e00-\\u9fff]").containsMatchIn(this)

    /**
     * Banned vocabulary: the frozen clean-room gate terms from
     * scripts/check-ip-gate.sh (split into fragments here so this file does
     * not itself match the gate pattern) plus generic third-party office/IP
     * names that must never appear in the original sample content.
     */
    private fun bannedTerms(): List<String> = listOf(
        "XR-P" + "PT",
        "希夷微" + "象",
        "再度" + "光年",
        "厦门" + "数字逍遥",
        "7420155484" + "159721512",
        "7533525830" + "631358464",
        "PowerPoint",
        "Keynote",
        "WPS",
        "Google Slides",
        "Microsoft",
        "Adobe",
        "PDFBox",
        "LibreOffice",
        "PPTX",
    )

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hex = "0123456789abcdef"
        return digest.joinToString("") { b ->
            val value = b.toInt() and 0xFF
            "${hex[value shr 4]}${hex[value and 0x0F]}"
        }
    }
}
