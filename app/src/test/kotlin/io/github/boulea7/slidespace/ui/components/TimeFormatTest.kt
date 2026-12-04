package io.github.boulea7.slidespace.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

/**
 * Pure formatter contract for the W1 timer capsule and the W2 notes
 * "saved · HH:mm" stamp. The HH:mm assertions use an explicit UTC zone so the
 * test is independent of the machine timezone (hard rule: no machine-dependent
 * assertions).
 */
class TimeFormatTest {

    @Test
    fun formatMmSsRendersZeroAndMinutesSeconds() {
        assertEquals("00:00", SlideTimeFormat.formatMmSs(0L))
        assertEquals("00:01", SlideTimeFormat.formatMmSs(1_000L))
        assertEquals("01:01", SlideTimeFormat.formatMmSs(61_000L))
        assertEquals("02:05", SlideTimeFormat.formatMmSs(125_000L))
        assertEquals("09:59", SlideTimeFormat.formatMmSs(599_000L))
    }

    @Test
    fun formatMmSsKeepsTotalMinutesBeyondOneHourAndClampsNegative() {
        // Per-page overtime can run past an hour; minutes are total (no hour wrap).
        assertEquals("61:01", SlideTimeFormat.formatMmSs(3_661_000L))
        assertEquals("00:00", SlideTimeFormat.formatMmSs(-5_000L))
    }

    @Test
    fun formatHmFormatsEpochInExplicitUtc() {
        val midnight = Instant.parse("2026-12-04T00:00:00Z").toEpochMilli()
        assertEquals("00:00", SlideTimeFormat.formatHm(midnight, ZoneOffset.UTC))

        val afternoon = Instant.parse("2026-12-04T14:05:00Z").toEpochMilli()
        assertEquals("14:05", SlideTimeFormat.formatHm(afternoon, ZoneOffset.UTC))

        val oneMinuteBefore = Instant.parse("2026-12-04T23:59:00Z").toEpochMilli()
        assertEquals("23:59", SlideTimeFormat.formatHm(oneMinuteBefore, ZoneOffset.UTC))
    }
}
