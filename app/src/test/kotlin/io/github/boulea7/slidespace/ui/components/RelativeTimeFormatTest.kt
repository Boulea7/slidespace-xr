package io.github.boulea7.slidespace.ui.components

import io.github.boulea7.slidespace.i18n.EnCopy
import io.github.boulea7.slidespace.i18n.ZhCopy
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

/**
 * Pure bucket contract for [SlideTimeFormat.formatRelative] (S13 recent-deck
 * shelf). Every timestamp is anchored to a fixed instant and the date branch
 * uses UTC, so the assertions are independent of the machine timezone and
 * clock (hard rule: CI fresh checkout must pass).
 */
class RelativeTimeFormatTest {

    private val nowMs: Long = Instant.parse("2026-12-05T12:00:00Z").toEpochMilli()

    private val zhLabels = RelativeLabels(
        justNow = ZhCopy.timeJustNow,
        minutesAgo = ZhCopy.timeMinutesAgo,
        hoursAgo = ZhCopy.timeHoursAgo,
        daysAgo = ZhCopy.timeDaysAgo,
    )

    private val enLabels = RelativeLabels(
        justNow = EnCopy.timeJustNow,
        minutesAgo = EnCopy.timeMinutesAgo,
        hoursAgo = EnCopy.timeHoursAgo,
        daysAgo = EnCopy.timeDaysAgo,
    )

    private fun format(epochMs: Long, labels: RelativeLabels = zhLabels): String =
        SlideTimeFormat.formatRelative(epochMs = epochMs, nowMs = nowMs, labels = labels, zone = ZoneOffset.UTC)

    @Test
    fun underOneMinuteRendersJustNowInBothLocales() {
        assertEquals("刚刚", format(nowMs))
        assertEquals("刚刚", format(nowMs - 1L))
        assertEquals("刚刚", format(nowMs - 59_999L))
        assertEquals("Just now", format(nowMs - 30_000L, enLabels))
    }

    @Test
    fun minuteBucketUsesWholeMinutesWithBoundaryAtSixtySeconds() {
        assertEquals("1 分钟前", format(nowMs - 60_000L))
        assertEquals("6 分钟前", format(nowMs - 6L * MINUTE_MS))
        assertEquals("59 分钟前", format(nowMs - 59L * MINUTE_MS - 1_000L))
        assertEquals("6 minutes ago", format(nowMs - 6L * MINUTE_MS, enLabels))
    }

    @Test
    fun hourBucketUsesWholeHoursWithBoundaryAtOneHour() {
        assertEquals("1 小时前", format(nowMs - HOUR_MS))
        assertEquals("3 小时前", format(nowMs - 3L * HOUR_MS))
        assertEquals("23 小时前", format(nowMs - 23L * HOUR_MS - 60_000L))
        assertEquals("3 hours ago", format(nowMs - 3L * HOUR_MS, enLabels))
    }

    @Test
    fun dayBucketUsesWholeDaysWithBoundaryAtSevenDays() {
        assertEquals("1 天前", format(nowMs - DAY_MS))
        assertEquals("2 天前", format(nowMs - 2L * DAY_MS))
        assertEquals("6 天前", format(nowMs - 6L * DAY_MS - HOUR_MS))
        assertEquals("2 days ago", format(nowMs - 2L * DAY_MS, enLabels))
    }

    @Test
    fun olderThanSevenDaysFormatsDateByYear() {
        // Exactly 7 days before the fixed now is 2026-11-28 (same year): MM-dd.
        assertEquals("11-28", format(nowMs - 7L * DAY_MS))
        // A same-year summer timestamp renders MM-dd in UTC.
        assertEquals("06-01", format(Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()))
        // A previous-year timestamp renders yyyy-MM-dd.
        assertEquals(
            "2025-01-15",
            format(Instant.parse("2025-01-15T00:00:00Z").toEpochMilli()),
        )
        assertEquals(
            "2025-01-15",
            format(Instant.parse("2025-01-15T00:00:00Z").toEpochMilli(), enLabels),
        )
    }

    @Test
    fun futureTimestampIsClampedToJustNow() {
        // Clock skew / fixture drift must never produce a negative "ago".
        assertEquals("刚刚", format(nowMs + HOUR_MS))
        assertEquals("Just now", format(nowMs + DAY_MS, enLabels))
    }

    private companion object {
        const val MINUTE_MS: Long = 60_000L
        const val HOUR_MS: Long = 60L * MINUTE_MS
        const val DAY_MS: Long = 24L * HOUR_MS
    }
}
