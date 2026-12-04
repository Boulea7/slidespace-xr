package io.github.boulea7.slidespace.ui.input

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import io.github.boulea7.slidespace.app.InputSource
import io.github.boulea7.slidespace.app.PointerTool
import io.github.boulea7.slidespace.app.SlideIntent
import io.github.boulea7.slidespace.app.input.KeyInput
import io.github.boulea7.slidespace.app.input.KeyRoute
import io.github.boulea7.slidespace.app.input.KeyRouteContext
import io.github.boulea7.slidespace.app.input.SlideKeyRouter
import io.github.boulea7.slidespace.domain.NormalizedPoint

/**
 * Mutable per-window keyboard/focus context shared by the root key handler and
 * the kit controls (WP7). The pure [SlideKeyRouter] stays JVM-testable; this
 * class only carries the live Compose focus/mode flags.
 *
 * Control focus is reference-counted because focus move callbacks can arrive in
 * either order between the old and new focused control.
 */
class SlideKeyContext {
    var textFocused: Boolean = false
        private set

    private var controlFocusCount: Int = 0
    var controlFocused: Boolean = false
        private set

    /**
     * True while the L laser-move hold is active (DPAD drives the point).
     * Backed by Compose state so [io.github.boulea7.slidespace.ui.audience.SlideCanvas]
     * recomposes and drives the laser full-bright / release-fade transition.
     */
    private val laserMoveHeldState = mutableStateOf(false)

    var laserMoveHeld: Boolean
        get() = laserMoveHeldState.value
        internal set(value) {
            laserMoveHeldState.value = value
        }

    fun setTextFocused(focused: Boolean) {
        textFocused = focused
    }

    fun setControlFocused(focused: Boolean) {
        controlFocusCount = (controlFocusCount + if (focused) 1 else -1).coerceAtLeast(0)
        controlFocused = controlFocusCount > 0
    }

    fun routeContext(): KeyRouteContext = KeyRouteContext(
        textFocused = textFocused,
        controlFocused = controlFocused,
        laserMoveHeld = laserMoveHeld,
    )
}

/**
 * Composition local carrying the active window's [SlideKeyContext]. Screenshot
 * trees render the pure content without a provider, so kit controls treat a
 * null local as "no focus reporting".
 */
val LocalSlideKeyContext = staticCompositionLocalOf<SlideKeyContext?> { null }

/**
 * Attach the frozen [SlideKeyRouter] to a window root's preview key path and
 * map every route to the single [dispatch] entry plus the window/back
 * callbacks. Unrouted keys return false so the Compose focus chain can activate
 * the focused button/slider/text field (Space/Enter/Tab).
 *
 * [deckActive] gates the four page-navigation routes (next/prev/first/last):
 * after S13 GoHome the Audience tree stays mounted with the deck session still
 * in state, but the HOME shelf is interactive, so flip keys must not turn the
 * background deck's pages. The Audience passes `state.phase == Phase.DECK`, the
 * Presenter passes `state.deck != null` and the Settings subwindow passes
 * `{ false }` (it has no page context). When inactive the route returns false
 * (not consumed).
 */
fun Modifier.slideKeyPreview(
    keyContext: SlideKeyContext,
    currentPoint: () -> NormalizedPoint?,
    currentTool: () -> PointerTool,
    pageCount: () -> Int,
    dispatch: (SlideIntent) -> Unit,
    onTogglePresenter: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    deckActive: () -> Boolean = { true },
): Modifier = this.onPreviewKeyEvent { keyEvent ->
    val native = keyEvent.nativeKeyEvent
    val input = KeyInput(
        keyCode = native.keyCode,
        action = native.action,
        repeatCount = native.repeatCount,
        metaState = native.metaState,
    )
    val route = SlideKeyRouter.route(input, keyContext.routeContext())
    val shift = SlideKeyRouter.isShiftDown(native.metaState)
    when (route) {
        KeyRoute.FLIP_NEXT -> if (deckActive()) {
            dispatch(SlideIntent.Flip(delta = 1, source = InputSource.KEYBOARD))
            true
        } else {
            false
        }
        KeyRoute.FLIP_PREV -> if (deckActive()) {
            dispatch(SlideIntent.Flip(delta = -1, source = InputSource.KEYBOARD))
            true
        } else {
            false
        }
        KeyRoute.FIRST -> if (deckActive()) {
            dispatch(SlideIntent.JumpTo(index = 0))
            true
        } else {
            false
        }
        KeyRoute.LAST -> if (deckActive()) {
            val count = pageCount()
            if (count > 0) dispatch(SlideIntent.JumpTo(index = count - 1))
            true
        } else {
            false
        }
        KeyRoute.TOGGLE_PRESENTER -> {
            onTogglePresenter()
            true
        }
        KeyRoute.OPEN_SETTINGS -> {
            onOpenSettings()
            true
        }
        KeyRoute.TIMER_TOGGLE -> {
            dispatch(SlideIntent.TimerPauseToggle)
            true
        }
        KeyRoute.TIMER_RESET -> {
            dispatch(SlideIntent.ResetPageTimer)
            true
        }
        KeyRoute.LASER_MOVE_BEGIN -> {
            keyContext.laserMoveHeld = true
            dispatch(SlideIntent.SetPointerTool(PointerTool.LASER))
            true
        }
        KeyRoute.LASER_MOVE_END -> {
            keyContext.laserMoveHeld = false
            true
        }
        KeyRoute.MOVE_UP,
        KeyRoute.MOVE_DOWN,
        KeyRoute.MOVE_LEFT,
        KeyRoute.MOVE_RIGHT,
        -> {
            val base = currentPoint() ?: NormalizedPoint(x = 0.5, y = 0.5)
            val next = SlideKeyRouter.movePoint(base, route, shift)
            dispatch(SlideIntent.MovePointer(point = next))
            true
        }
        KeyRoute.TOGGLE_POINTER -> {
            val nextTool = if (currentTool() == PointerTool.NONE) PointerTool.LASER else PointerTool.NONE
            dispatch(SlideIntent.SetPointerTool(nextTool))
            true
        }
        KeyRoute.TOGGLE_BLANK_VEIL -> {
            dispatch(SlideIntent.ToggleBlankVeil)
            true
        }
        KeyRoute.TOGGLE_BOOKMARK -> {
            dispatch(SlideIntent.ToggleBookmark)
            true
        }
        KeyRoute.BACK -> {
            onBack()
            true
        }
        KeyRoute.NONE -> false
    }
}

/** True when the native event is an ACTION_DOWN (helper for text-field shortcuts). */
fun AndroidKeyEvent.isActionDown(): Boolean = action == AndroidKeyEvent.ACTION_DOWN
