package io.github.boulea7.slidespace.ui.components

import io.github.boulea7.slidespace.i18n.CopyFormat
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Localized relative-time labels for the S13 recent-deck shelf. The four
 * templates use the single-brace `{n}` token ([CopyFormat]); [justNow] has no
 * placeholder. zh/en callers pass [io.github.boulea7.slidespace.i18n.ZhCopy] /
 * [io.github.boulea7.slidespace.i18n.EnCopy] time keys.
 */
data class RelativeLabels(
    val justNow: String,
    val minutesAgo: String,
    val hoursAgo: String,
    val daysAgo: String,
)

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

    /**
     * Format a library `lastOpenedAtEpochMs` relative to [nowMs] (S13 shelf):
     * - under 60 s: [RelativeLabels.justNow];
     * - under 60 min: `{n}` minutes ago;
     * - under 24 h: `{n}` hours ago;
     * - under 7 days: `{n}` days ago;
     * - older: `MM-dd` when the timestamp is in the same calendar year as
     *   [nowMs] in [zone], otherwise `yyyy-MM-dd`.
     *
     * Future timestamps (clock skew / fixture drift) are clamped to zero
     * elapsed and render as "just now". The function is pure and JVM-tested
     * with an explicit UTC zone.
     */
    fun formatRelative(
        epochMs: Long,
        nowMs: Long,
        labels: RelativeLabels,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val elapsed = (nowMs - epochMs).coerceAtLeast(0L)
        return when {
            elapsed < MILLIS_PER_MINUTE -> labels.justNow
            elapsed < MILLIS_PER_HOUR ->
                CopyFormat.format(labels.minutesAgo, "n" to elapsed / MILLIS_PER_MINUTE)
            elapsed < MILLIS_PER_DAY ->
                CopyFormat.format(labels.hoursAgo, "n" to elapsed / MILLIS_PER_HOUR)
            elapsed < MILLIS_PER_WEEK ->
                CopyFormat.format(labels.daysAgo, "n" to elapsed / MILLIS_PER_DAY)
            else -> {
                val opened = Instant.ofEpochMilli(epochMs).atZone(zone)
                val now = Instant.ofEpochMilli(nowMs).atZone(zone)
                val formatter = if (opened.year == now.year) MD_FORMATTER else YMD_FORMATTER
                formatter.format(opened)
            }
        }
    }

    private val MD_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MM-dd", Locale.ROOT)
    private val YMD_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT)

    private const val MILLIS_PER_SECOND: Long = 1_000L
    private const val SECONDS_PER_MINUTE: Long = 60L
    private const val MILLIS_PER_MINUTE: Long = MILLIS_PER_SECOND * SECONDS_PER_MINUTE
    private const val MILLIS_PER_HOUR: Long = MILLIS_PER_MINUTE * 60L
    private const val MILLIS_PER_DAY: Long = MILLIS_PER_HOUR * 24L
    private const val MILLIS_PER_WEEK: Long = MILLIS_PER_DAY * 7L
}
