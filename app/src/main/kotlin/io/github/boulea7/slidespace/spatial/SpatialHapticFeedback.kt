package io.github.boulea7.slidespace.spatial

import com.pico.spatial.ui.platform.ControllerHapticConfiguration
import com.pico.spatial.ui.platform.HandControllerHapticType

/**
 * SlideSpace "Zero Hover Buzz" baseline (same verified MIT pattern as the
 * matrix sibling apps): hover / press / step system haptics are all disabled
 * so passive gaze sweeps and ray movement never cause motor fatigue. Only
 * deliberate commit actions get a short <= 20 ms pulse later (WP9), routed
 * through the PICO controller haptic port (no android Vibrator, hence no
 * VIBRATE permission).
 */
val ZeroHoverBuzzHapticConfiguration: ControllerHapticConfiguration =
    ControllerHapticConfiguration(
        hover = HandControllerHapticType.None,
        press = HandControllerHapticType.None,
        step = HandControllerHapticType.None,
        none = HandControllerHapticType.None,
    )
