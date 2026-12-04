package io.github.boulea7.slidespace.app.input

import io.github.boulea7.slidespace.domain.NormalizedPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contract tests for the pure-Kotlin [SlideKeyRouter] (SPEC 3.10 frozen key
 * table / 3.11 back priority / 5.10): the 19-route closed set, the full
 * key mapping, auto-repeat suppression, the L hold laser mode with repeatable
 * DPAD moves, Shift step doubling, clamped move points, and focus yielding
 * (text editor owns every key except Esc; a focused control owns Space).
 */
class SlideKeyRouterTest {

    private val defaultContext = KeyRouteContext()

    private fun down(
        keyCode: Int,
        repeatCount: Int = 0,
        metaState: Int = 0,
        action: Int = SlideKeyRouter.ACTION_DOWN,
    ): KeyInput = KeyInput(
        keyCode = keyCode,
        action = action,
        repeatCount = repeatCount,
        metaState = metaState,
    )

    @Test
    fun routeSetIsTheFrozenNineteenValues() {
        assertEquals(19, KeyRoute.values().size)
        val names = KeyRoute.values().map { it.name }.toSet()
        setOf(
            "FLIP_NEXT", "FLIP_PREV", "FIRST", "LAST",
            "TOGGLE_PRESENTER", "OPEN_SETTINGS", "TIMER_TOGGLE", "TIMER_RESET",
            "LASER_MOVE_BEGIN", "LASER_MOVE_END",
            "MOVE_UP", "MOVE_DOWN", "MOVE_LEFT", "MOVE_RIGHT",
            "TOGGLE_POINTER", "TOGGLE_BLANK_VEIL", "TOGGLE_BOOKMARK",
            "BACK", "NONE",
        ).forEach { expected ->
            assertTrue("missing route $expected", names.contains(expected))
        }
    }

    @Test
    fun bKeyRoutesToToggleBlankVeilAndKKeyTogglesBookmarkWhileCStaysNone() {
        // S10: B is the blank-veil toggle on the default (no text/control focus)
        // route. S11: K is the bookmark toggle; C (subtitle) stays reserved.
        assertEquals(
            KeyRoute.TOGGLE_BLANK_VEIL,
            SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_B), defaultContext),
        )
        assertEquals(
            KeyRoute.TOGGLE_BOOKMARK,
            SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_K), defaultContext),
        )
        assertEquals(
            KeyRoute.NONE,
            SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_C), defaultContext),
        )
    }

    @Test
    fun kKeyTogglesBookmarkRoute() {
        // K maps to the new TOGGLE_BOOKMARK route on a plain down event; the
        // bridge dispatches SlideIntent.ToggleBookmark (current page).
        val route = SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_K), defaultContext)
        assertEquals(KeyRoute.TOGGLE_BOOKMARK, route)
        // A key release is never a discrete action route.
        assertEquals(
            KeyRoute.NONE,
            SlideKeyRouter.route(
                down(SlideKeyRouter.KEYCODE_K, action = SlideKeyRouter.ACTION_UP),
                defaultContext,
            ),
        )
    }

    @Test
    fun defaultContextMapsTheFullFrozenTable() {
        val table: Map<Int, KeyRoute> = mapOf(
            SlideKeyRouter.KEYCODE_RIGHT to KeyRoute.FLIP_NEXT,
            SlideKeyRouter.KEYCODE_DPAD_RIGHT to KeyRoute.FLIP_NEXT,
            SlideKeyRouter.KEYCODE_PAGE_DOWN to KeyRoute.FLIP_NEXT,
            SlideKeyRouter.KEYCODE_SPACE to KeyRoute.FLIP_NEXT,
            SlideKeyRouter.KEYCODE_LEFT to KeyRoute.FLIP_PREV,
            SlideKeyRouter.KEYCODE_DPAD_LEFT to KeyRoute.FLIP_PREV,
            SlideKeyRouter.KEYCODE_PAGE_UP to KeyRoute.FLIP_PREV,
            SlideKeyRouter.KEYCODE_HOME to KeyRoute.FIRST,
            SlideKeyRouter.KEYCODE_END to KeyRoute.LAST,
            SlideKeyRouter.KEYCODE_P to KeyRoute.TOGGLE_PRESENTER,
            SlideKeyRouter.KEYCODE_S to KeyRoute.OPEN_SETTINGS,
            SlideKeyRouter.KEYCODE_T to KeyRoute.TIMER_TOGGLE,
            SlideKeyRouter.KEYCODE_R to KeyRoute.TIMER_RESET,
            SlideKeyRouter.KEYCODE_L to KeyRoute.LASER_MOVE_BEGIN,
            SlideKeyRouter.KEYCODE_O to KeyRoute.TOGGLE_POINTER,
            SlideKeyRouter.KEYCODE_ESCAPE to KeyRoute.BACK,
        )
        table.forEach { (keyCode, expected) ->
            assertEquals("keyCode=$keyCode", expected, SlideKeyRouter.route(down(keyCode), defaultContext))
        }
    }

    @Test
    fun reservedCAndUnknownKeysRouteToNone() {
        listOf(
            SlideKeyRouter.KEYCODE_C,
            999, // unmapped synthetic code
            SlideKeyRouter.KEYCODE_ENTER,
            SlideKeyRouter.KEYCODE_TAB,
        ).forEach { keyCode ->
            assertEquals("keyCode=$keyCode must stay unconsumed",
                KeyRoute.NONE, SlideKeyRouter.route(down(keyCode), defaultContext))
        }
    }

    @Test
    fun autoRepeatOfDiscreteActionsIsIgnored() {
        listOf(
            SlideKeyRouter.KEYCODE_RIGHT,
            SlideKeyRouter.KEYCODE_PAGE_DOWN,
            SlideKeyRouter.KEYCODE_SPACE,
            SlideKeyRouter.KEYCODE_LEFT,
            SlideKeyRouter.KEYCODE_HOME,
            SlideKeyRouter.KEYCODE_END,
            SlideKeyRouter.KEYCODE_P,
            SlideKeyRouter.KEYCODE_S,
            SlideKeyRouter.KEYCODE_T,
            SlideKeyRouter.KEYCODE_R,
            SlideKeyRouter.KEYCODE_L,
            SlideKeyRouter.KEYCODE_O,
            SlideKeyRouter.KEYCODE_ESCAPE,
            SlideKeyRouter.KEYCODE_B,
            SlideKeyRouter.KEYCODE_K,
        ).forEach { keyCode ->
            assertEquals(
                "repeat of keyCode=$keyCode must be NONE",
                KeyRoute.NONE,
                SlideKeyRouter.route(down(keyCode, repeatCount = 1), defaultContext),
            )
            assertEquals(
                "repeat count 5 of keyCode=$keyCode must be NONE",
                KeyRoute.NONE,
                SlideKeyRouter.route(down(keyCode, repeatCount = 5), defaultContext),
            )
        }
    }

    @Test
    fun keyReleaseEndsLaserHoldOnlyForL() {
        assertEquals(
            KeyRoute.LASER_MOVE_END,
            SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_L, action = SlideKeyRouter.ACTION_UP), defaultContext),
        )
        listOf(
            SlideKeyRouter.KEYCODE_RIGHT,
            SlideKeyRouter.KEYCODE_SPACE,
            SlideKeyRouter.KEYCODE_P,
            SlideKeyRouter.KEYCODE_ESCAPE,
        ).forEach { keyCode ->
            assertEquals(
                "ACTION_UP of keyCode=$keyCode is not a route",
                KeyRoute.NONE,
                SlideKeyRouter.route(down(keyCode, action = SlideKeyRouter.ACTION_UP), defaultContext),
            )
        }
    }

    @Test
    fun laserHoldMapsDpadToMovesAndAllowsRepeats() {
        val laser = KeyRouteContext(laserMoveHeld = true)

        assertEquals(KeyRoute.MOVE_UP, SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_DPAD_UP), laser))
        assertEquals(KeyRoute.MOVE_DOWN, SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_DPAD_DOWN), laser))
        assertEquals(KeyRoute.MOVE_LEFT, SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_DPAD_LEFT), laser))
        assertEquals(KeyRoute.MOVE_RIGHT, SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_DPAD_RIGHT), laser))

        // Auto-repeat is allowed for continuous laser movement.
        assertEquals(
            KeyRoute.MOVE_RIGHT,
            SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_DPAD_RIGHT, repeatCount = 7), laser),
        )
        assertEquals(
            KeyRoute.MOVE_UP,
            SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_DPAD_UP, repeatCount = 12), laser),
        )

        // While held, non-DPAD discrete keys still route normally.
        assertEquals(KeyRoute.TOGGLE_PRESENTER, SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_P), laser))
        assertEquals(KeyRoute.BACK, SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_ESCAPE), laser))

        // The L release still ends the hold even with the laser context set.
        assertEquals(
            KeyRoute.LASER_MOVE_END,
            SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_L, action = SlideKeyRouter.ACTION_UP), laser),
        )
    }

    @Test
    fun textFocusYieldsEveryKeyExceptEscape() {
        val typing = KeyRouteContext(textFocused = true)

        assertEquals(KeyRoute.BACK, SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_ESCAPE), typing))

        listOf(
            SlideKeyRouter.KEYCODE_RIGHT,
            SlideKeyRouter.KEYCODE_LEFT,
            SlideKeyRouter.KEYCODE_PAGE_UP,
            SlideKeyRouter.KEYCODE_PAGE_DOWN,
            SlideKeyRouter.KEYCODE_SPACE,
            SlideKeyRouter.KEYCODE_HOME,
            SlideKeyRouter.KEYCODE_END,
            SlideKeyRouter.KEYCODE_P,
            SlideKeyRouter.KEYCODE_S,
            SlideKeyRouter.KEYCODE_T,
            SlideKeyRouter.KEYCODE_R,
            SlideKeyRouter.KEYCODE_L,
            SlideKeyRouter.KEYCODE_O,
            SlideKeyRouter.KEYCODE_B,
            SlideKeyRouter.KEYCODE_K,
            SlideKeyRouter.KEYCODE_C,
            SlideKeyRouter.KEYCODE_ENTER,
            SlideKeyRouter.KEYCODE_TAB,
        ).forEach { keyCode ->
            assertEquals(
                "text-focused editor must own keyCode=$keyCode",
                KeyRoute.NONE,
                SlideKeyRouter.route(down(keyCode), typing),
            )
        }

        // Repeated keys inside a text field are also unrouted.
        assertEquals(
            KeyRoute.NONE,
            SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_RIGHT, repeatCount = 2), typing),
        )
    }

    @Test
    fun controlFocusHandsSpaceToFocusChainButKeepsFlipKeys() {
        val focusedControl = KeyRouteContext(controlFocused = true)

        // Space/Enter activate the focused Compose control: the router must not
        // flip pages or otherwise consume them.
        assertEquals(KeyRoute.NONE, SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_SPACE), focusedControl))
        assertEquals(KeyRoute.NONE, SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_ENTER), focusedControl))

        // Arrow / Page keys still drive the deck (and slider focus uses the
        // same events via the Compose focus chain when appropriate).
        assertEquals(KeyRoute.FLIP_NEXT, SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_RIGHT), focusedControl))
        assertEquals(KeyRoute.FLIP_NEXT, SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_PAGE_DOWN), focusedControl))
        assertEquals(KeyRoute.FLIP_PREV, SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_LEFT), focusedControl))

        // Esc still has back priority over a focused control.
        assertEquals(KeyRoute.BACK, SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_ESCAPE), focusedControl))

        // B previews the veil toggle even while a control has focus (the root
        // preview key path runs first); K toggles the bookmark the same way;
        // C stays reserved.
        assertEquals(
            KeyRoute.TOGGLE_BLANK_VEIL,
            SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_B), focusedControl),
        )
        assertEquals(
            KeyRoute.TOGGLE_BOOKMARK,
            SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_K), focusedControl),
        )
        assertEquals(
            KeyRoute.NONE,
            SlideKeyRouter.route(down(SlideKeyRouter.KEYCODE_C), focusedControl),
        )
    }

    @Test
    fun shiftDetectionAndLaserStepsAreFrozen() {
        assertEquals(false, SlideKeyRouter.isShiftDown(0))
        assertEquals(true, SlideKeyRouter.isShiftDown(SlideKeyRouter.META_SHIFT_ON))
        assertEquals(true, SlideKeyRouter.isShiftDown(SlideKeyRouter.META_SHIFT_ON or 0x40))

        assertEquals(0.02, SlideKeyRouter.laserStep(shift = false), 1e-12)
        assertEquals(0.08, SlideKeyRouter.laserStep(shift = true), 1e-12)
    }

    @Test
    fun movePointAppliesDirectionStepAndClampsToUnitSquare() {
        val center = NormalizedPoint.CENTER

        assertEquals(NormalizedPoint(0.52, 0.5), SlideKeyRouter.movePoint(center, KeyRoute.MOVE_RIGHT, shift = false))
        assertEquals(NormalizedPoint(0.48, 0.5), SlideKeyRouter.movePoint(center, KeyRoute.MOVE_LEFT, shift = false))
        assertEquals(NormalizedPoint(0.5, 0.48), SlideKeyRouter.movePoint(center, KeyRoute.MOVE_UP, shift = false))
        assertEquals(NormalizedPoint(0.5, 0.52), SlideKeyRouter.movePoint(center, KeyRoute.MOVE_DOWN, shift = false))

        // Shift doubles the coarse step.
        assertEquals(NormalizedPoint(0.58, 0.5), SlideKeyRouter.movePoint(center, KeyRoute.MOVE_RIGHT, shift = true))
        assertEquals(NormalizedPoint(0.5, 0.42), SlideKeyRouter.movePoint(center, KeyRoute.MOVE_UP, shift = true))

        // Clamping at all four edges.
        assertEquals(NormalizedPoint(0.0, 0.5),
            SlideKeyRouter.movePoint(NormalizedPoint(0.01, 0.5), KeyRoute.MOVE_LEFT, shift = false))
        assertEquals(NormalizedPoint(1.0, 0.5),
            SlideKeyRouter.movePoint(NormalizedPoint(0.99, 0.5), KeyRoute.MOVE_RIGHT, shift = false))
        assertEquals(NormalizedPoint(0.5, 0.0),
            SlideKeyRouter.movePoint(NormalizedPoint(0.5, 0.01), KeyRoute.MOVE_UP, shift = false))
        assertEquals(NormalizedPoint(0.5, 1.0),
            SlideKeyRouter.movePoint(NormalizedPoint(0.5, 0.99), KeyRoute.MOVE_DOWN, shift = false))

        // Shift step overshoot clamps.
        assertEquals(NormalizedPoint(1.0, 1.0),
            SlideKeyRouter.movePoint(NormalizedPoint(0.95, 0.95), KeyRoute.MOVE_DOWN, shift = true)
                .let { SlideKeyRouter.movePoint(it, KeyRoute.MOVE_RIGHT, shift = true) })
    }

    @Test
    fun repeatedMovesWalkAcrossTheCanvasAndStopAtTheEdge() {
        var point = NormalizedPoint(0.0, 0.0)
        repeat(10) {
            point = SlideKeyRouter.movePoint(point, KeyRoute.MOVE_RIGHT, shift = false)
        }
        assertEquals(0.2, point.x, 1e-12)
        assertEquals(0.0, point.y, 0.0)

        repeat(100) {
            point = SlideKeyRouter.movePoint(point, KeyRoute.MOVE_RIGHT, shift = false)
        }
        assertEquals(1.0, point.x, 0.0)
    }

    @Test
    fun movePointReturnsSamePointForNonMoveRoutes() {
        val point = NormalizedPoint(0.3, 0.7)
        listOf(
            KeyRoute.FLIP_NEXT,
            KeyRoute.FLIP_PREV,
            KeyRoute.FIRST,
            KeyRoute.LAST,
            KeyRoute.TOGGLE_PRESENTER,
            KeyRoute.OPEN_SETTINGS,
            KeyRoute.TIMER_TOGGLE,
            KeyRoute.TIMER_RESET,
            KeyRoute.LASER_MOVE_BEGIN,
            KeyRoute.LASER_MOVE_END,
            KeyRoute.TOGGLE_POINTER,
            KeyRoute.TOGGLE_BLANK_VEIL,
            KeyRoute.TOGGLE_BOOKMARK,
            KeyRoute.BACK,
            KeyRoute.NONE,
        ).forEach { route ->
            val moved = SlideKeyRouter.movePoint(point, route, shift = true)
            assertEquals(point, moved)
            assertSame(point, moved)
        }
    }

    @Test
    fun keyInputDefaultsMatchAndroidDownEvent() {
        val event = KeyInput(SlideKeyRouter.KEYCODE_P)
        assertEquals(SlideKeyRouter.ACTION_DOWN, event.action)
        assertEquals(0, event.repeatCount)
        assertEquals(0, event.metaState)

        val context = KeyRouteContext()
        assertEquals(false, context.textFocused)
        assertEquals(false, context.controlFocused)
        assertEquals(false, context.laserMoveHeld)
    }
}
