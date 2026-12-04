package io.github.boulea7.slidespace.screenshot

import io.github.boulea7.slidespace.app.ConfirmRequest
import io.github.boulea7.slidespace.app.PageLoad
import io.github.boulea7.slidespace.app.Phase
import io.github.boulea7.slidespace.app.SlideSettings
import io.github.boulea7.slidespace.app.SlideState
import io.github.boulea7.slidespace.domain.DeckKind
import io.github.boulea7.slidespace.domain.SlideDeck
import io.github.boulea7.slidespace.domain.TimerSnapshot
import io.github.boulea7.slidespace.domain.UriKind
import io.github.boulea7.slidespace.i18n.AppLanguage
import io.github.boulea7.slidespace.sample.SampleDeckContent
import io.github.boulea7.slidespace.sample.SampleSlideArtRenderer

/**
 * Deterministic WP8 presenter / settings / leaf fixtures. The presenter frame
 * is the locked [SampleDeckContent] 11-page deck at 0-based index 5 (page 6,
 * the NOTES_TIMER slide whose notes-card + timer-ring diagram matches the
 * W2 notes editor and timer card) with every thumbnail token Ready so the
 * [io.github.boulea7.slidespace.ui.presenter.ThumbnailStrip] and
 * [io.github.boulea7.slidespace.ui.presenter.NextPageThumb] render real
 * [SampleSlideArtRenderer] pages; the current page carries a full 1280x720
 * token while the other tiles carry 720x406 (2x of the 360x203dp next-thumb
 * slot).
 */
object PresenterScreenFixtures {

    const val PRESENTER_QUALIFIERS: String = "w1000dp-h760dp-xhdpi"
    const val PRESENTER_WIDTH_PX: Int = 1000 * 2
    const val PRESENTER_HEIGHT_PX: Int = 760 * 2

    const val SETTINGS_QUALIFIERS: String = "w380dp-h1480dp-xhdpi"
    const val SETTINGS_WIDTH_PX: Int = 380 * 2
    const val SETTINGS_HEIGHT_PX: Int = 1480 * 2

    const val CONFIRM_QUALIFIERS: String = "w560dp-h460dp-xhdpi"
    const val CONFIRM_WIDTH_PX: Int = 560 * 2
    const val CONFIRM_HEIGHT_PX: Int = 460 * 2

    const val TIMER_QUALIFIERS: String = "w440dp-h320dp-xhdpi"
    const val TIMER_WIDTH_PX: Int = 440 * 2
    const val TIMER_HEIGHT_PX: Int = 320 * 2

    const val NOTES_QUALIFIERS: String = "w460dp-h420dp-xhdpi"
    const val NOTES_WIDTH_PX: Int = 460 * 2
    const val NOTES_HEIGHT_PX: Int = 420 * 2

    const val STRIP_QUALIFIERS: String = "w1600dp-h150dp-xhdpi"
    const val STRIP_WIDTH_PX: Int = 1600 * 2
    const val STRIP_HEIGHT_PX: Int = 150 * 2

    /** Locked sample deck page count (11, aligned with [SampleDeckContent]). */
    const val PAGE_COUNT: Int = SampleDeckContent.PAGE_COUNT
    // 0-based index 5 = 1-based page 6 = SampleDiagram.NOTES_TIMER; its
    // notes-card + timer-ring artwork matches the W2 notes editor and timer.
    const val CURRENT_INDEX: Int = 5

    const val NOTES_ZH: String =
        "开场先用 30 秒说明今天的三个问题。\n" +
            "第一页：回顾上一节的关键结论，注意第 3 行的数据。\n" +
            "结尾：回到主线，邀请提问。"

    const val NOTES_EN: String =
        "Open with the three questions for today (30 seconds).\n" +
            "Page one: recap the key conclusion from last session.\n" +
            "Close: return to the main line and take questions."

    /** Fixed stamp rendered as `Saved · HH:mm` in the test JVM timezone. */
    const val SAVED_AT_MS: Long = 1_764_826_800_000L

    private val presenterDeckZh: SlideDeck = SlideDeck(
        id = "fixture-presenter-sha",
        kind = DeckKind.SAMPLE,
        sourceName = SampleDeckContent.SAMPLE_NAME_ZH,
        pageCount = PAGE_COUNT,
        sizeBytes = 1_842_000L,
        uriKind = UriKind.ASSET_SAMPLE,
    )

    private val presenterDeckEn: SlideDeck = presenterDeckZh.copy(
        sourceName = SampleDeckContent.SAMPLE_NAME_EN,
    )

    /** Build Ready page states for all pages; current gets the full-size token. */
    private fun allReadyPageStates(): Map<Int, PageLoad> =
        (0 until PAGE_COUNT).associateWith { index ->
            if (index == CURRENT_INDEX) {
                val token = StoreScreenFixtures.FixturePageToken(
                    index = index, widthPx = FULL_PAGE_W, heightPx = FULL_PAGE_H,
                )
                PageLoad.Ready(token = token, widthPx = FULL_PAGE_W, heightPx = FULL_PAGE_H)
            } else {
                val token = StoreScreenFixtures.FixturePageToken(
                    index = index, widthPx = THUMB_W, heightPx = THUMB_H, thumb = true,
                )
                PageLoad.Ready(token = token, widthPx = THUMB_W, heightPx = THUMB_H)
            }
        }

    /**
     * W2 zh frame: page 6 (NOTES_TIMER), normal 00:42 timer, multi-line notes
     * with stamp. S11 bookmarks are 0-based indices {1,4,7} -> 1-based pages
     * 2/5/8 (the thumbnail badges and the three-row panel use this set).
     */
    fun presenterZh(): SlideState = SlideState(
        phase = Phase.DECK,
        language = AppLanguage.ZH,
        settings = SlideSettings(language = AppLanguage.ZH, timerTargetSeconds = 60),
        deck = presenterDeckZh,
        currentIndex = CURRENT_INDEX,
        pageStates = allReadyPageStates(),
        notesDraft = NOTES_ZH,
        notesSavedAtMs = SAVED_AT_MS,
        timer = TimerSnapshot(
            pageIndex = CURRENT_INDEX,
            accumulatedMs = 42_000L,
            running = true,
            overtimeSec = 0L,
        ),
        bookmarks = setOf(1, 4, 7),
    )

    /** W2 en frame with English notes/copy, the English sample name and bookmarks {2,4}. */
    fun presenterEn(): SlideState = SlideState(
        phase = Phase.DECK,
        language = AppLanguage.EN,
        settings = SlideSettings(language = AppLanguage.EN, timerTargetSeconds = 60),
        deck = presenterDeckEn,
        currentIndex = CURRENT_INDEX,
        pageStates = allReadyPageStates(),
        notesDraft = NOTES_EN,
        notesSavedAtMs = SAVED_AT_MS,
        timer = TimerSnapshot(
            pageIndex = CURRENT_INDEX,
            accumulatedMs = 42_000L,
            running = true,
            overtimeSec = 0L,
        ),
        bookmarks = setOf(2, 4),
    )

    /** Overtime timer leaf: 02:05 against a 60s target with 65s overtime. */
    fun overtimeTimerZh(): SlideState = SlideState(
        phase = Phase.DECK,
        language = AppLanguage.ZH,
        settings = SlideSettings(language = AppLanguage.ZH, timerTargetSeconds = 60),
        deck = presenterDeckZh,
        currentIndex = CURRENT_INDEX,
        timer = TimerSnapshot(
            pageIndex = CURRENT_INDEX,
            accumulatedMs = 125_000L,
            running = true,
            overtimeSec = 65L,
        ),
    )

    /** Clear-all confirm card leaf state. */
    fun clearAllConfirmZh(): SlideState = SlideState(
        language = AppLanguage.ZH,
        settings = SlideSettings(language = AppLanguage.ZH),
        confirm = ConfirmRequest.ClearAllData,
    )

    /** Settings zh fixture: non-default laser/spot/timer/text values to show wiring. */
    fun settingsZh(): SlideState = SlideState(
        language = AppLanguage.ZH,
        settings = SlideSettings(
            language = AppLanguage.ZH,
            laserColorArgb = SlideSettings.DEFAULT_LASER_COLOR_ARGB,
            spotRadiusFraction = 0.18,
            timerTargetSeconds = 90,
            textScale = 1.15f,
            highContrast = false,
            reduceMotion = true,
            hapticsEnabled = true,
        ),
    )

    /** Settings en fixture with high contrast on (opaque panel) and amber laser. */
    fun settingsEn(): SlideState = SlideState(
        language = AppLanguage.EN,
        settings = SlideSettings(
            language = AppLanguage.EN,
            laserColorArgb = LASER_AMBER_ARGB,
            spotRadiusFraction = 0.10,
            timerTargetSeconds = 120,
            textScale = 1.3f,
            highContrast = true,
            reduceMotion = false,
            hapticsEnabled = false,
        ),
    )

    private const val FULL_PAGE_W: Int = 1280
    private const val FULL_PAGE_H: Int = 720
    private const val THUMB_W: Int = 720
    private const val THUMB_H: Int = 406
    private const val LASER_AMBER_ARGB: Long = 0xFFB97E1FL
}
