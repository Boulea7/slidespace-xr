package io.github.boulea7.slidespace.ui.components

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.roundToInt

/** Make a slider node keyboard-focusable when enabled (Tab reaches it). */
fun Modifier.focusableIfEnabled(enabled: Boolean): Modifier = this.focusable(enabled = enabled)

/**
 * DPAD left/right (and up/down) stepping for the custom [SlideSlider]. Shift
 * multiplies the step by 5 for coarse adjustment. The event is consumed when
 * the value changes so the window-root router never sees arrow keys while a
 * slider is focused (the Settings subwindow is a separate Spatial surface).
 */
fun Modifier.onSliderKeyEvent(
    enabled: Boolean,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    keyStep: Float,
    value: Float,
    onValueChange: (Float) -> Unit,
): Modifier = this.onKeyEvent { event ->
    if (!enabled || event.nativeKeyEvent.action != AndroidKeyEvent.ACTION_DOWN) {
        return@onKeyEvent false
    }
    val native = event.nativeKeyEvent
    val direction = when (native.keyCode) {
        AndroidKeyEvent.KEYCODE_DPAD_RIGHT, AndroidKeyEvent.KEYCODE_DPAD_UP -> 1f
        AndroidKeyEvent.KEYCODE_DPAD_LEFT, AndroidKeyEvent.KEYCODE_DPAD_DOWN -> -1f
        else -> return@onKeyEvent false
    }
    val coarse = if (native.isShiftPressed) keyStep * 5f else keyStep
    val next = snapSliderValue(value + direction * coarse, range, step)
    if (next != value) onValueChange(next)
    true
}

/** Tap-to-set and horizontal-drag gestures mapped to the slider range. */
fun Modifier.pointerSliderGestures(
    enabled: Boolean,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    onValueChange: (Float) -> Unit,
): Modifier {
    val tap = Modifier.pointerInput(enabled, range, step) {
        if (!enabled) return@pointerInput
        detectTapGestures { offset ->
            val fraction = (offset.x / size.width).coerceIn(0f, 1f)
            onValueChange(snapSliderValue(range.start + fraction * (range.endInclusive - range.start), range, step))
        }
    }
    val drag = Modifier.pointerInput(enabled, range, step) {
        if (!enabled) return@pointerInput
        detectHorizontalDragGestures(
            onDragStart = { offset ->
                val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                onValueChange(snapSliderValue(range.start + fraction * (range.endInclusive - range.start), range, step))
            },
            onHorizontalDrag = { change, _ ->
                change.consume()
                val fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                onValueChange(snapSliderValue(range.start + fraction * (range.endInclusive - range.start), range, step))
            },
        )
    }
    return this.then(tap).then(drag)
}

/** Snap a raw slider value to [step] (when positive) and clamp to [range]. */
fun snapSliderValue(
    raw: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
): Float {
    val clamped = raw.coerceIn(range.start, range.endInclusive)
    if (step <= 0f) return clamped
    val steps = (clamped / step).roundToInt()
    return (steps * step).coerceIn(range.start, range.endInclusive)
}
