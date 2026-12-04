/*
 * SpatialHapticFeedback.kt — SlideSpace controller haptics (WP9 / SPEC §3.6).
 *
 * Adapted from the MIT-licensed musicspace-xr helper
 * (app/src/main/kotlin/io/github/boulea7/musicspace/spatial/SpatialHapticFeedback.kt,
 * Copyright (c) 2026 Boulea7) and re-packaged for SlideSpace. The verified
 * "Zero Hover Buzz" configuration pattern and the composition-bound haptic
 * port are kept unchanged in shape; only the cue set and frozen pulse
 * parameters are SlideSpace-specific.
 *
 * SPDX-License-Identifier: MIT
 */
package io.github.boulea7.slidespace.spatial

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.pico.spatial.ui.platform.ControllerHapticConfiguration
import com.pico.spatial.ui.platform.HandController
import com.pico.spatial.ui.platform.HandControllerHapticType
import com.pico.spatial.ui.platform.LocalHandControllerHaptic
import com.pico.spatial.ui.platform.SpatialHandControllerHaptic
import io.github.boulea7.slidespace.app.ports.HapticPort
import io.github.boulea7.slidespace.app.ports.NoopHapticPort

/**
 * SlideSpace "Zero Hover Buzz" baseline (same verified MIT pattern as the
 * matrix sibling apps): hover / press / step system haptics are all disabled
 * so passive gaze sweeps and ray movement never cause motor fatigue. Only
 * deliberate commit actions get a short <= 24 ms pulse via
 * [SlideSpatialHaptics], routed through the PICO controller haptic port (no
 * android Vibrator, hence no VIBRATE permission).
 */
val ZeroHoverBuzzHapticConfiguration: ControllerHapticConfiguration =
    ControllerHapticConfiguration(
        hover = HandControllerHapticType.None,
        press = HandControllerHapticType.None,
        step = HandControllerHapticType.None,
        none = HandControllerHapticType.None,
    )

/**
 * PICO controller haptic port implementing the WP8 [HapticPort] seam.
 *
 * Frozen cue parameters (WP9 task contract; level 0..100, frequency
 * 50..500 Hz, duration 5..200 ms are the SDK legal ranges and
 * [HandControllerHapticType.coerceToValidRange] clamps defensively):
 * - [flip] page turn via any channel: level 32 / 220 Hz / 12 ms (short tick);
 * - [laserLock] laser tool engage / trigger lock: 40 / 180 / 18 ms;
 * - [overtime] per-page timer crosses its target: 60 / 120 / 24 ms
 *   (lower-frequency warning tick, distinct from the page tick);
 * - [importDone] import job finishes and the deck session opens: 32 / 220 /
 *   14 ms (confirm pulse).
 *
 * Every call is wrapped in try/catch: on a non-PICO runtime or an unavailable
 * haptic service the cue is a silent no-op, so the 30-minute soak, Roborazzi
 * frames and plain JVM tests never crash. This never touches
 * `android.os.Vibrator`; the manifest therefore keeps zero uses-permission.
 */
class SlideSpatialHaptics(
    private val platformHaptic: SpatialHandControllerHaptic,
) : HapticPort {

    override fun flip() = pulse(level = FLIP_LEVEL, frequencyHz = FLIP_FREQUENCY, durationMs = FLIP_DURATION_MS)

    override fun laserLock() = pulse(
        level = LASER_LOCK_LEVEL,
        frequencyHz = LASER_LOCK_FREQUENCY,
        durationMs = LASER_LOCK_DURATION_MS,
    )

    override fun overtime() = pulse(
        level = OVERTIME_LEVEL,
        frequencyHz = OVERTIME_FREQUENCY,
        durationMs = OVERTIME_DURATION_MS,
    )

    override fun importDone() = pulse(
        level = IMPORT_DONE_LEVEL,
        frequencyHz = IMPORT_DONE_FREQUENCY,
        durationMs = IMPORT_DONE_DURATION_MS,
    )

    /** Emit one custom controller pulse on [hand] with a guarded call. */
    fun pulse(
        level: Int,
        frequencyHz: Int,
        durationMs: Int,
        hand: HandController = HandController.Right,
    ) {
        val customType = HandControllerHapticType.custom(
            level = level.coerceIn(0, 100),
            frequency = frequencyHz.coerceIn(50, 500),
            duration = durationMs.coerceIn(5, 200),
        ).coerceToValidRange()
        try {
            platformHaptic.feedback(customType, hand)
        } catch (_: Throwable) {
            // Non-PICO runtime / haptic service unavailable: silent no-op.
        }
    }

    private companion object {
        const val FLIP_LEVEL: Int = 32
        const val FLIP_FREQUENCY: Int = 220
        const val FLIP_DURATION_MS: Int = 12

        const val LASER_LOCK_LEVEL: Int = 40
        const val LASER_LOCK_FREQUENCY: Int = 180
        const val LASER_LOCK_DURATION_MS: Int = 18

        const val OVERTIME_LEVEL: Int = 60
        const val OVERTIME_FREQUENCY: Int = 120
        const val OVERTIME_DURATION_MS: Int = 24

        const val IMPORT_DONE_LEVEL: Int = 32
        const val IMPORT_DONE_FREQUENCY: Int = 220
        const val IMPORT_DONE_DURATION_MS: Int = 14
    }
}

/**
 * Process-wide mutable haptic bridge (WP9).
 *
 * [io.github.boulea7.slidespace.platform.SlideAppContainer] exposes its
 * [HapticPort] as a settings-gated wrapper around this bridge; the Compose
 * window graph attaches the composition-provided [SlideSpatialHaptics] via
 * [attach] in a `DisposableEffect` and detaches on dispose. The delegate is
 * [Volatile], so cues fired from controller/UI side effects always reach the
 * latest composition-bound port.
 *
 * Before first composition, in JVM controller tests (which inject their own
 * fake/Noop port and never use this object) and in Roborazzi screenshots
 * (where [rememberSlideHapticPort] yields [NoopHapticPort]), the delegate is
 * the no-op port, so haptic calls are safe everywhere.
 */
object SlideHapticBridge : HapticPort {

    @Volatile
    var delegate: HapticPort = NoopHapticPort
        private set

    /** Attach the composition-provided haptic port (typically [SlideSpatialHaptics]). */
    fun attach(port: HapticPort) {
        delegate = port
    }

    /** Detach [port] only if it is still the active delegate. */
    fun detach(port: HapticPort) {
        if (delegate === port) {
            delegate = NoopHapticPort
        }
    }

    override fun flip() = delegate.flip()

    override fun laserLock() = delegate.laserLock()

    override fun overtime() = delegate.overtime()

    override fun importDone() = delegate.importDone()
}

/**
 * Provide the composition-bound [HapticPort] for a window tree.
 *
 * Inside the PICO Spatial host [LocalHandControllerHaptic] is the real
 * `SpatialHandControllerHapticImpl`; in Robolectric/Roborazzi screenshot tests
 * and plain previews the CompositionLocal falls back to the SDK's internal
 * `InvalidSpatialHandControllerHaptic` sentinel (whose `feedback` only logs).
 * That sentinel is Kotlin-`internal` in the SDK, so it is detected by its
 * runtime class name; in that case we return [NoopHapticPort] so screenshot
 * frames never touch the haptic service and no error log is emitted.
 */
@Composable
fun rememberSlideHapticPort(): HapticPort {
    val platformHaptic = LocalHandControllerHaptic.current
    return remember(platformHaptic) {
        if (platformHaptic.javaClass.name == INVALID_HAPTIC_CLASS_NAME) {
            NoopHapticPort
        } else {
            SlideSpatialHaptics(platformHaptic)
        }
    }
}

private const val INVALID_HAPTIC_CLASS_NAME =
    "com.pico.spatial.ui.platform.InvalidSpatialHandControllerHaptic"
