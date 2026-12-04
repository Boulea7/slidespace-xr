package io.github.boulea7.slidespace.ui.components

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pure time formatters for the audience timer capsule and the presenter
 * "saved · HH:mm" note stamp (WP7/WP8). No Android dependencies so the
 * functions run on the plain JVM and are covered by [TimeFormatTest].
 */
object SlideTimeFormat {

    private val HM_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

    /**
     * Format an elapsed duration in milliseconds as `mm:ss` (minutes are the
     * total whole minutes, so a long overtime page can read `65:03` rather than
     * wrapping into hours). Used by the W1 capsule and W2 TimerCard.
     */
    fun formatMmSs(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L) / MILLIS_PER_SECOND)
        val minutes = totalSeconds / SECONDS_PER_MINUTE
        val seconds = totalSeconds % SECONDS_PER_MINUTE
        return "%02d:%02d".format(Locale.ROOT, minutes, seconds)
    }

    /**
     * Format a wall-clock epoch millis (a notes-save timestamp from the
     * injected [io.github.boulea7.slidespace.domain.Clock]) as `HH:mm` in the
     * given [zone]. Production uses the device default zone; deterministic tests
     * pass [ZoneOffset.UTC].
     */
    fun formatHm(epochMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        HM_FORMATTER.format(Instant.ofEpochMilli(epochMs).atZone(zone))

    private const val MILLIS_PER_SECOND: Long = 1_000L
    private const val SECONDS_PER_MINUTE: Long = 60L
}
