package io.github.boulea7.slidespace.app.input

import io.github.boulea7.slidespace.domain.NormalizedPoint

/**
 * Frozen physical-keyboard route for SlideSpace (SPEC section 3.10 / 3.11 and
 * the WP2 task contract). Key-code integers mirror `android.view.KeyEvent` so
 * this arbiter stays pure Kotlin and JVM-testable; the platform Compose key
 * handler passes the raw `KeyEvent.keyCode/action/repeatCount/metaState` in.
 *
 * Arbitration rules (frozen for the P0 cut):
 * - auto-repeat (`repeatCount > 0`) of discrete actions is ignored;
 * - while the L laser-move hold is active, DPAD events move the laser and
 *   repeats are allowed for continuous movement;
 * - inside a text field every global key yields to the editor except Esc
 *   (back priority); Ctrl/Cmd+S is left to the NotesEditor;
 * - Space flips only when neither text nor a control has focus, otherwise it
 *   activates the focused Compose control via the focus chain;
 * - The S10 blank-veil key B is registered as [KeyRoute.TOGGLE_BLANK_VEIL];
 *   like every discrete action its auto-repeats are ignored. The S11 bookmark
 *   key K is registered as [KeyRoute.TOGGLE_BOOKMARK] (toggles the current
 *   page; the bookmark panel itself is opened from the W2 title bar). The P1
 *   subtitle key C stays unregistered and routes to [KeyRoute.NONE] so there
 *   are no dead keys.
 */
enum class KeyRoute {
    FLIP_NEXT,
    FLIP_PREV,
    FIRST,
    LAST,
    TOGGLE_PRESENTER,
    OPEN_SETTINGS,
    TIMER_TOGGLE,
    TIMER_RESET,
    LASER_MOVE_BEGIN,
    LASER_MOVE_END,
    MOVE_UP,
    MOVE_DOWN,
    MOVE_LEFT,
    MOVE_RIGHT,
    TOGGLE_POINTER,
    TOGGLE_BLANK_VEIL,
    TOGGLE_BOOKMARK,
    BACK,
    NONE,
}

/**
 * Constructed key event. [action] mirrors KeyEvent.ACTION_DOWN (0) /
 * ACTION_UP (1); [metaState] mirrors KeyEvent meta bits (shift mask = 1).
 */
data class KeyInput(
    val keyCode: Int,
    val action: Int = SlideKeyRouter.ACTION_DOWN,
    val repeatCount: Int = 0,
    val metaState: Int = 0,
)

/**
 * Focus / mode context for routing.
 * @param textFocused a text editor (notes) has focus: global shortcuts yield.
 * @param controlFocused a non-text control (button/slider) has focus: Space
 *   is handed to the focus chain.
 * @param laserMoveHeld the L hold is active: DPAD drives the laser point.
 */
data class KeyRouteContext(
    val textFocused: Boolean = false,
    val controlFocused: Boolean = false,
    val laserMoveHeld: Boolean = false,
)

object SlideKeyRouter {

    // android.view.KeyEvent constant values (kept literal for pure-JVM tests).
    const val ACTION_DOWN: Int = 0
    const val ACTION_UP: Int = 1
    const val META_SHIFT_ON: Int = 0x1

    const val KEYCODE_HOME: Int = 3
    const val KEYCODE_BACK: Int = 4
    const val KEYCODE_DPAD_UP: Int = 19
    const val KEYCODE_DPAD_DOWN: Int = 20
    const val KEYCODE_DPAD_LEFT: Int = 21
    const val KEYCODE_DPAD_RIGHT: Int = 22
    // android.view.KeyEvent has no separate "right arrow" code: the arrow keys
    // are the DPAD codes (KEYCODE_DPAD_RIGHT == 22).
    const val KEYCODE_RIGHT: Int = 22
    const val KEYCODE_LEFT: Int = 21
    const val KEYCODE_SPACE: Int = 62
    const val KEYCODE_ENTER: Int = 66
    const val KEYCODE_TAB: Int = 61
    const val KEYCODE_PAGE_UP: Int = 92
    const val KEYCODE_PAGE_DOWN: Int = 93
    const val KEYCODE_ESCAPE: Int = 111
    const val KEYCODE_END: Int = 123

    // Letter key codes (A=29 .. Z=54).
    const val KEYCODE_B: Int = 30
    const val KEYCODE_C: Int = 31
    const val KEYCODE_K: Int = 39
    const val KEYCODE_L: Int = 40
    const val KEYCODE_O: Int = 43
    const val KEYCODE_P: Int = 44
    const val KEYCODE_R: Int = 46
    const val KEYCODE_S: Int = 47
    const val KEYCODE_T: Int = 48

    /** Laser keyboard step: 0.02 normalized per press, 0.08 with Shift. */
    fun laserStep(shift: Boolean): Double = if (shift) SHIFT_STEP else NORMAL_STEP

    fun isShiftDown(metaState: Int): Boolean = (metaState and META_SHIFT_ON) != 0

    /**
     * Move [current] laser/spotlight point by one routed direction using
     * [laserStep]; the result is clamped to `[0,1]`. Non-move routes return
     * the point unchanged.
     */
    fun movePoint(current: NormalizedPoint, route: KeyRoute, shift: Boolean): NormalizedPoint {
        val step = laserStep(shift)
        val dx: Double
        val dy: Double
        when (route) {
            KeyRoute.MOVE_LEFT -> { dx = -step; dy = 0.0 }
            KeyRoute.MOVE_RIGHT -> { dx = step; dy = 0.0 }
            KeyRoute.MOVE_UP -> { dx = 0.0; dy = -step }
            KeyRoute.MOVE_DOWN -> { dx = 0.0; dy = step }
            else -> return current
        }
        return NormalizedPoint.clamped(current.x + dx, current.y + dy)
    }

    /** Route one constructed key event under [context]. */
    fun route(event: KeyInput, context: KeyRouteContext = KeyRouteContext()): KeyRoute {
        // Laser hold + DPAD: continuous movement including auto-repeats.
        if (context.laserMoveHeld && event.action == ACTION_DOWN && isDpad(event.keyCode)) {
            return dpadMoveRoute(event.keyCode)
        }

        // Discrete actions ignore auto-repeat.
        if (event.repeatCount > 0) return KeyRoute.NONE

        // Key release: only the L hold ends the laser-move mode.
        if (event.action == ACTION_UP) {
            return if (event.keyCode == KEYCODE_L) KeyRoute.LASER_MOVE_END else KeyRoute.NONE
        }

        // Esc is the universal back priority key, even inside a text field.
        if (event.keyCode == KEYCODE_ESCAPE) return KeyRoute.BACK

        // Text focus: the editor owns every other key (including Ctrl/Cmd+S).
        if (context.textFocused) return KeyRoute.NONE

        return when (event.keyCode) {
            KEYCODE_RIGHT, KEYCODE_PAGE_DOWN -> KeyRoute.FLIP_NEXT
            KEYCODE_SPACE ->
                if (context.controlFocused) KeyRoute.NONE else KeyRoute.FLIP_NEXT
            KEYCODE_LEFT, KEYCODE_PAGE_UP -> KeyRoute.FLIP_PREV
            KEYCODE_HOME -> KeyRoute.FIRST
            KEYCODE_END -> KeyRoute.LAST
            KEYCODE_P -> KeyRoute.TOGGLE_PRESENTER
            KEYCODE_S -> KeyRoute.OPEN_SETTINGS
            KEYCODE_T -> KeyRoute.TIMER_TOGGLE
            KEYCODE_R -> KeyRoute.TIMER_RESET
            KEYCODE_L -> KeyRoute.LASER_MOVE_BEGIN
            KEYCODE_O -> KeyRoute.TOGGLE_POINTER
            // S10: B toggles the blank veil. S11: K toggles the current-page
            // bookmark. C (subtitle) remains a reserved P1 key and routes NONE.
            KEYCODE_B -> KeyRoute.TOGGLE_BLANK_VEIL
            KEYCODE_K -> KeyRoute.TOGGLE_BOOKMARK
            KEYCODE_C -> KeyRoute.NONE
            else -> KeyRoute.NONE
        }
    }

    private fun isDpad(keyCode: Int): Boolean =
        keyCode == KEYCODE_DPAD_UP ||
            keyCode == KEYCODE_DPAD_DOWN ||
            keyCode == KEYCODE_DPAD_LEFT ||
            keyCode == KEYCODE_DPAD_RIGHT

    private fun dpadMoveRoute(keyCode: Int): KeyRoute = when (keyCode) {
        KEYCODE_DPAD_UP -> KeyRoute.MOVE_UP
        KEYCODE_DPAD_DOWN -> KeyRoute.MOVE_DOWN
        KEYCODE_DPAD_LEFT -> KeyRoute.MOVE_LEFT
        KEYCODE_DPAD_RIGHT -> KeyRoute.MOVE_RIGHT
        else -> KeyRoute.NONE
    }

    private const val NORMAL_STEP: Double = 0.02
    private const val SHIFT_STEP: Double = 0.08
}
