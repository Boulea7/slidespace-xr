package io.github.boulea7.slidespace.app

import io.github.boulea7.slidespace.domain.DeckKind
import io.github.boulea7.slidespace.domain.NormalizedPoint
import io.github.boulea7.slidespace.domain.SlideDeck
import io.github.boulea7.slidespace.domain.TimerSnapshot
import io.github.boulea7.slidespace.domain.UriKind
import io.github.boulea7.slidespace.i18n.AppLanguage

/**
 * Top-level application phase (SPEC section 5.4).
 * - [HOME]: library / import entry surface.
 * - [IMPORTING]: an import copy/hash/probe job is running; [SlideState.importProgress]
 *   carries done/total.
 * - [DECK]: a deck session is open; W1 audience and W2 presenter collect the
 *   same state.
 */
enum class Phase { HOME, IMPORTING, DECK }

/**
 * Source channel of a page navigation intent. The reducer treats all four
 * sources identically so keyboard, controller ray, gaze pinch and pointer
 * drag are indistinguishable in the state stream (SPEC S04).
 */
enum class InputSource { KEYBOARD, CONTROLLER, GAZE, POINTER }

/**
 * Exclusive pointer tool mode (SPEC 5.4 / 5.9). [LASER] and [SPOTLIGHT] share
 * one [NormalizedPoint] landing point; selecting one tool clears the other
 * implicitly because only one enum value is held in state.
 */
enum class PointerTool { NONE, LASER, SPOTLIGHT }

/**
 * User settings (SPEC 5.4). Every constrained field is normalized by
 * [normalized] before a [SlideSettings] enters [SlideState] or reaches a
 * [io.github.boulea7.slidespace.app.ports.SettingsPort]:
 * - [spotRadiusFraction] is clamped to `0.08..0.25` (default `0.14`);
 * - [timerTargetSeconds] is clamped to `30..300` and snapped to a 5 s step
 *   (default `60`);
 * - [textScale] is snapped to one of `1.0 / 1.15 / 1.3` (default `1.0`).
 *
 * [laserColorArgb] is an ARGB colour packed as a Long (the deep teal brand ink
 * default is `0xFF12B5AC`); the data layer persists it as a JSON Long.
 */
data class SlideSettings(
    val language: AppLanguage = AppLanguage.ZH,
    val laserColorArgb: Long = DEFAULT_LASER_COLOR_ARGB,
    val spotRadiusFraction: Double = DEFAULT_SPOT_RADIUS,
    val timerTargetSeconds: Int = DEFAULT_TIMER_TARGET_SECONDS,
    val textScale: Float = DEFAULT_TEXT_SCALE,
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val subtitleEnabled: Boolean = false,
    val guideBarDismissed: Boolean = false,
    val onboardingDone: Boolean = false,
    /** S10 blank-veil first-use risk acknowledgement (persisted; default false). */
    val veilRiskAcknowledged: Boolean = false,
) {

    /** Return a copy with every constrained field normalized to its contract. */
    fun normalized(): SlideSettings = copy(
        laserColorArgb = laserColorArgb and ARGB_MASK,
        spotRadiusFraction = spotRadiusFraction.coerceIn(MIN_SPOT_RADIUS, MAX_SPOT_RADIUS),
        timerTargetSeconds = snapTimerTarget(timerTargetSeconds),
        textScale = snapTextScale(textScale),
    )

    companion object {
        const val DEFAULT_LASER_COLOR_ARGB: Long = 0xFF12B5ACL
        const val DEFAULT_SPOT_RADIUS: Double = 0.14
        const val MIN_SPOT_RADIUS: Double = 0.08
        const val MAX_SPOT_RADIUS: Double = 0.25
        const val DEFAULT_TIMER_TARGET_SECONDS: Int = 60
        const val MIN_TIMER_TARGET_SECONDS: Int = 30
        const val MAX_TIMER_TARGET_SECONDS: Int = 300
        const val TIMER_STEP_SECONDS: Int = 5
        const val DEFAULT_TEXT_SCALE: Float = 1f

        /** Allowed text scale steps (SPEC 5.4). */
        val ALLOWED_TEXT_SCALES: List<Float> = listOf(1f, 1.15f, 1.3f)

        private const val ARGB_MASK: Long = 0xFFFFFFFFL

        /** Clamp to 30..300 then round to the nearest multiple of 5. */
        fun snapTimerTarget(value: Int): Int {
            val clamped = value.coerceIn(MIN_TIMER_TARGET_SECONDS, MAX_TIMER_TARGET_SECONDS)
            val roundedSteps = Math.round(
                clamped.toDouble() / TIMER_STEP_SECONDS.toDouble(),
            )
            val stepped = (roundedSteps * TIMER_STEP_SECONDS).toInt()
            return stepped.coerceIn(MIN_TIMER_TARGET_SECONDS, MAX_TIMER_TARGET_SECONDS)
        }

        /** Snap to the nearest allowed text scale. */
        fun snapTextScale(value: Float): Float =
            ALLOWED_TEXT_SCALES.minByOrNull { kotlin.math.abs(it - value) } ?: DEFAULT_TEXT_SCALE
    }
}

/**
 * One row of the deck library (`decks-index.json`, SPEC 5.7 / 5.8). [id] is
 * the content SHA-256 for single-file decks (or the ordered per-page hash
 * digest for image groups) and is the storage key for notes/bookmarks/resume/
 * dwell. [persistFailed] records a failed `takePersistableUriPermission`
 * without blocking the import.
 */
data class DeckSummary(
    val id: String,
    val kind: DeckKind,
    val sourceName: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val importedAtEpochMs: Long,
    val lastOpenedAtEpochMs: Long,
    val uriKind: UriKind,
    val persistFailed: Boolean = false,
) {
    /** Reconstruct the domain [SlideDeck] handed to the controller/renderer. */
    fun toDeck(): SlideDeck = SlideDeck(
        id = id,
        kind = kind,
        sourceName = sourceName,
        pageCount = pageCount,
        sizeBytes = sizeBytes,
        uriKind = uriKind,
    )
}

/**
 * Per-page render state (SPEC 5.4). This sealed type never holds a Bitmap:
 * [Ready.token] is an opaque renderer/cache token (the production adapter
 * owns the bitmap lifecycle and byte budgets from SPEC 5.6).
 */
sealed class PageLoad {
    /** A render request is in flight (or a stale result was not published). */
    data object Loading : PageLoad()

    /** The page rendered successfully; [token] is opaque to the state layer. */
    data class Ready(val token: Any, val widthPx: Int, val heightPx: Int) : PageLoad()

    /** The page failed to open/render; the UI shows a placeholder + retry. */
    data object Failed : PageLoad()
}

/** Import queue progress (SPEC 5.7 `ImportQueue` StateFlow). [labelKey] is an i18n key only. */
data class ImportProgress(
    val done: Int,
    val total: Int,
    val labelKey: String = "import_progress",
)

/**
 * A transient status banner. [key] is a bilingual string-table key (no
 * user-visible literal lives in code); [params] carries placeholder values
 * such as a deck hash; [epoch] orders/replaces banners deterministically.
 */
data class StatusBanner(
    val key: String,
    val params: Map<String, Any> = emptyMap(),
    val epoch: Long,
)

/**
 * A modal confirmation request (SPEC 5.4). The `ClearAllData` / `DeleteDeck`
 * intents only open the request; [SlideIntent.Confirm] executes it and
 * [SlideIntent.CancelConfirm] dismisses it.
 */
sealed interface ConfirmRequest {
    /** Confirm wiping the whole private SlideSpace data root. */
    data object ClearAllData : ConfirmRequest

    /** Confirm deleting one deck's canonical copy and its four JSON kinds. */
    data class DeleteDeck(val hash: String) : ConfirmRequest
}

/**
 * The single process-wide SlideSpace state (SPEC section 5.4). W1 Audience,
 * W2 Presenter and the Settings subwindow collect this same [SlideState] via
 * [SlideController.state]; there is no second page index or timer.
 *
 * Invariant enforced by [SlideController.reduce]: when [deck] is non-null,
 * [currentIndex] is always in `0..deck.pageCount-1`.
 */
data class SlideState(
    val phase: Phase = Phase.HOME,
    val language: AppLanguage = AppLanguage.ZH,
    val settings: SlideSettings = SlideSettings(),
    val decks: List<DeckSummary> = emptyList(),
    val deck: SlideDeck? = null,
    val currentIndex: Int = 0,
    val pageStates: Map<Int, PageLoad> = emptyMap(),
    val notesDraft: String = "",
    val notesSavedAtMs: Long? = null,
    val timer: TimerSnapshot = TimerSnapshot(pageIndex = 0, accumulatedMs = 0L, running = false),
    val bookmarks: Set<Int> = emptySet(),
    val resumePromptPage: Int? = null,
    val pointerTool: PointerTool = PointerTool.NONE,
    val laserPoint: NormalizedPoint? = null,
    val blankVeil: Boolean = false,
    val subtitleVisible: Boolean = false,
    val presenterOpen: Boolean = false,
    val settingsOpen: Boolean = false,
    val onboardingDone: Boolean = false,
    val importProgress: ImportProgress? = null,
    val banner: StatusBanner? = null,
    val confirm: ConfirmRequest? = null,
) {
    /** Number of pages in the open deck, or 0 on the HOME phase. */
    val pageCount: Int get() = deck?.pageCount ?: 0
}
