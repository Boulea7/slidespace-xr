package io.github.boulea7.slidespace.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contract tests for [NaturalOrder] (SPEC 3.4 / 5.7 / 5.10): numeric segments
 * compare by value so `2.jpg < 10.jpg`; equal values with leading zeros lock
 * the canonical shorter-run convention (`1.jpg < 001.jpg`); non-digit runs
 * compare case-insensitively; the comparator is symmetric and the sorted list
 * is a stable total order.
 */
class NaturalOrderTest {

    @Test
    fun locksRequiredNumericOrdering() {
        assertTrue("2.jpg must sort before 10.jpg", NaturalOrder.naturalCompare("2.jpg", "10.jpg") < 0)
        assertTrue("10.jpg must sort after 2.jpg", NaturalOrder.naturalCompare("10.jpg", "2.jpg") > 0)

        val sorted = NaturalOrder.naturalSorted(listOf("10.jpg", "2.jpg", "1.jpg"))
        assertEquals(listOf("1.jpg", "2.jpg", "10.jpg"), sorted)
    }

    @Test
    fun locksLeadingZeroConvention() {
        // Equal numeric value: the canonical form with fewer leading zeros wins.
        assertTrue(NaturalOrder.naturalCompare("1.jpg", "001.jpg") < 0)
        assertTrue(NaturalOrder.naturalCompare("001.jpg", "1.jpg") > 0)
        assertEquals(0, NaturalOrder.naturalCompare("001.jpg", "001.jpg"))

        val sorted = NaturalOrder.naturalSorted(listOf("001.jpg", "1.jpg", "01.jpg"))
        // "1" (len 1) < "01" (len 2) < "001" (len 3), all value 1.
        assertEquals(listOf("1.jpg", "01.jpg", "001.jpg"), sorted)
    }

    @Test
    fun ordersMixedLetterPrefixesAndMultipleNumericFields() {
        val names = listOf("img10.png", "img2.png", "img01.png", "img1.png")
        assertEquals(
            listOf("img1.png", "img01.png", "img2.png", "img10.png"),
            NaturalOrder.naturalSorted(names),
        )

        // Multiple numeric fields are compared segment by segment.
        val multi = NaturalOrder.naturalSorted(
            listOf("slide10-2.jpg", "slide2-10.jpg", "slide2-2.jpg", "slide1-1.jpg"),
        )
        assertEquals(
            listOf("slide1-1.jpg", "slide2-2.jpg", "slide2-10.jpg", "slide10-2.jpg"),
            multi,
        )
    }

    @Test
    fun nonDigitRunsAreCaseInsensitive() {
        assertTrue(NaturalOrder.naturalCompare("photo2.jpg", "Photo10.jpg") < 0)
        assertEquals(0, NaturalOrder.naturalCompare("ABC.JPG", "abc.jpg"))
        // Case-insensitive keys compare equal even with a numeric suffix.
        assertEquals(0, NaturalOrder.naturalCompare("B1.png", "b1.png"))
        // Sorting orders by the case-insensitive key but preserves the original
        // spelling of each input element (stable sort).
        assertEquals(
            listOf("a1.png", "A2.png", "B1.png"),
            NaturalOrder.naturalSorted(listOf("B1.png", "a1.png", "A2.png")),
        )
    }

    @Test
    fun emptyAndSingleElementListsAreStable() {
        assertEquals(emptyList<String>(), NaturalOrder.naturalSorted(emptyList()))
        val single = listOf("only.jpg")
        assertEquals(single, NaturalOrder.naturalSorted(single))
    }

    @Test
    fun comparatorIsSymmetricAndTransitiveAcrossFixtures() {
        val fixtures = listOf(
            "2.jpg", "10.jpg", "1.jpg", "001.jpg", "01.jpg",
            "img1.png", "img01.png", "img2.png", "img10.png",
            "Photo2.jpg", "photo10.jpg", "ABC.JPG", "abc.jpg",
            "slide1-1.jpg", "slide2-2.jpg", "slide2-10.jpg", "slide10-2.jpg",
            "z", "a", "a1", "a01", "a10", "a-b", "a2-b",
        )
        fixtures.forEach { a ->
            fixtures.forEach { b ->
                val ab = NaturalOrder.naturalCompare(a, b)
                val ba = NaturalOrder.naturalCompare(b, a)
                // Strict sign opposition (zero only when equal).
                assertTrue(
                    "expected opposite signs for $a/$b: $ab vs $ba",
                    (ab == 0 && ba == 0) || (ab < 0 && ba > 0) || (ab > 0 && ba < 0),
                )
            }
        }

        // The sorted result must be non-decreasing under the comparator.
        val sorted = NaturalOrder.naturalSorted(fixtures)
        for (i in 1 until sorted.size) {
            assertTrue(
                "not sorted at $i: ${sorted[i - 1]} > ${sorted[i]}",
                NaturalOrder.naturalCompare(sorted[i - 1], sorted[i]) <= 0,
            )
        }
    }
}
