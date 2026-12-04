package io.github.boulea7.slidespace.app

import io.github.boulea7.slidespace.domain.NormalizedPoint
import io.github.boulea7.slidespace.i18n.AppLanguage

/**
 * Closed set of every intent the three surfaces (W1 Audience, W2 Presenter,
 * Settings subwindow) and the platform lifecycle can dispatch to the single
 * [SlideController] (SPEC section 5.4). New work packages may extend this
 * sealed set together with their adapter (e.g. image/tree imports); the WP3
 * contract is exactly the P0 core below.
 *
 * Every intent is reduced by the pure [SlideController.reduce]; side effects
 * (ports, executors, renderer) happen after the state transition.
 */
sealed interface SlideIntent {

    /** Import a PDF/one-shot document from a SAF/VIEW source descriptor. */
    data class OpenPdf(val source: UriSource) : SlideIntent

    /** Open the code-generated original sample deck (S18). */
    data object OpenSample : SlideIntent

    /** Reopen a deck already present in the library by its content hash. */
    data class OpenDeck(val hash: String) : SlideIntent

    /**
     * Navigate by a signed page delta (typically +1/-1). [source] records the
     * channel; all channels reduce identically.
     */
    data class Flip(val delta: Int, val source: InputSource = InputSource.KEYBOARD) : SlideIntent

    /** Jump directly to a 0-based page; out-of-range indices are rejected. */
    data class JumpTo(val index: Int) : SlideIntent

    /** Notes editor text changed; the controller updates the draft and debounces persistence. */
    data class NotesChanged(val text: String) : SlideIntent

    /** Immediate notes save (Ctrl/Cmd+S, editor done, explicit button). */
    data object SaveNotesNow : SlideIntent

    /** Pause/resume the current-page presentation timer. */
    data object TimerPauseToggle : SlideIntent

    /** Reset the current page's un-settled timer segment (R key). */
    data object ResetPageTimer : SlideIntent

    /** Toggle the bookmark on the current page (storage seam; no P0 UI entry). */
    data object ToggleBookmark : SlideIntent

    /**
     * Toggle the bookmark on an arbitrary 0-based page (S11 bookmark panel
     * rows / remove actions). Out-of-range indices are ignored by the reducer;
     * the resulting set is persisted through the bookmark port.
     */
    data class ToggleBookmarkAt(val index: Int) : SlideIntent

    /**
     * Return to the W1 HOME library (S13 Home button / shelf navigation).
     * The open deck session — deck, current page, bookmarks, render state and
     * the renderer itself — is preserved; only [SlideState.phase] becomes
     * [Phase.HOME], so reopening the same deck resumes the live session.
     */
    data object GoHome : SlideIntent

    /** Toggle the white glass blank veil (flag seam; no P0 UI entry). */
    data object ToggleBlankVeil : SlideIntent

    /** Select the exclusive pointer tool (NONE/LASER/SPOTLIGHT). */
    data class SetPointerTool(val tool: PointerTool) : SlideIntent

    /** Move the shared laser/spotlight landing point; null clears it. */
    data class MovePointer(val point: NormalizedPoint?) : SlideIntent

    /** Replace settings; values are normalized and debounce-persisted. */
    data class UpdateSettings(val settings: SlideSettings) : SlideIntent

    /** Switch bilingual language synchronously and persist it. */
    data class SetLanguage(val language: AppLanguage) : SlideIntent

    /** Toggle the local subtitle strip visibility (subtitle networking is deferred). */
    data object ToggleSubtitle : SlideIntent

    /** Open/close the W2 Presenter window surface; closing never stops the show. */
    data class SetPresenterOpen(val open: Boolean) : SlideIntent

    /** Open/close the 380 dp Settings subwindow. */
    data class SetSettingsOpen(val open: Boolean) : SlideIntent

    /** Accept the resume prompt: jump to the remembered page. */
    data class ResumeAt(val index: Int) : SlideIntent

    /** Dismiss the resume prompt and start rendering from page 1 (index 0). */
    data object StartFromFirst : SlideIntent

    /** Request deletion of one deck; opens the confirm request. */
    data class DeleteDeck(val hash: String) : SlideIntent

    /** Request wiping all SlideSpace data; opens the confirm request. */
    data object ClearAllData : SlideIntent

    /** Dismiss the current status banner. */
    data object DismissBanner : SlideIntent

    /** Execute the pending [ConfirmRequest]. */
    data object Confirm : SlideIntent

    /** Cancel the pending [ConfirmRequest]. */
    data object CancelConfirm : SlideIntent

    /**
     * Activity/window onStop lifecycle: settle dwell, persist resume/settings
     * and force-flush notes. The deck session and controller stay alive.
     */
    data object OnStop : SlideIntent

    /** Periodic timer tick: refresh the timer snapshot from the dwell clock. */
    data object Tick : SlideIntent
}
