package io.github.boulea7.slidespace.spatial

import com.pico.spatial.ui.platform.HandController
import com.pico.spatial.ui.platform.HandControllerHapticType
import com.pico.spatial.ui.platform.SpatialHandControllerHaptic
import io.github.boulea7.slidespace.app.ports.RecordingHapticPort
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP9 controller-haptic contract: [SlideSpatialHaptics] maps the four P0 cues
 * to the frozen short-pulse parameters (level / frequency Hz / duration ms,
 * all inside the SDK legal ranges), routes through the PICO
 * [SpatialHandControllerHaptic] (never android Vibrator), and swallows
 * service failures as a no-op. [SlideHapticBridge] attach/detach routing is
 * locked too.
 *
 * The SDK exposes level/frequency/duration as `internal` mangled getters
 * (`getLevel$platform_release`, ...); the test reads them reflectively so it
 * asserts the actual pulse values sent to the platform.
 */
class SlideSpatialHapticsTest {

    private class RecordingPlatformHaptic : SpatialHandControllerHaptic {
        val calls: MutableList<Pair<HandControllerHapticType, HandController>> = mutableListOf()
        var attempts: Int = 0
        var throwOnFeedback: Boolean = false

        override fun feedback(type: HandControllerHapticType, handController: HandController) {
            attempts++
            if (throwOnFeedback) throw IllegalStateException("haptic service unavailable")
            calls += type to handController
        }

        fun params(type: HandControllerHapticType): IntArray = intArrayOf(
            readMangledInt(type, "getLevel\$platform_release"),
            readMangledInt(type, "getFrequency\$platform_release"),
            readMangledInt(type, "getDuration\$platform_release"),
        )

        private fun readMangledInt(target: Any, method: String): Int =
            target.javaClass.getMethod(method).invoke(target) as Int
    }

    @Test
    fun fourCuesUseFrozenShortPulseParameters() {
        val platform = RecordingPlatformHaptic()
        val haptics = SlideSpatialHaptics(platform)

        haptics.flip()
        haptics.laserLock()
        haptics.overtime()
        haptics.importDone()

        assertEquals(4, platform.calls.size)
        assertArrayEquals(intArrayOf(32, 220, 12), platform.params(platform.calls[0].first))
        assertArrayEquals(intArrayOf(40, 180, 18), platform.params(platform.calls[1].first))
        assertArrayEquals(intArrayOf(60, 120, 24), platform.params(platform.calls[2].first))
        assertArrayEquals(intArrayOf(32, 220, 14), platform.params(platform.calls[3].first))

        // All pulses target the right controller hand by default and stay legal.
        platform.calls.forEach { (type, hand) ->
            assertEquals(HandController.Right, hand)
            val (level, freq, duration) = platform.params(type)
            assertTrue("level $level out of 0..100", level in 0..100)
            assertTrue("frequency $freq out of 50..500", freq in 50..500)
            assertTrue("duration $duration out of 5..200", duration in 5..200)
        }
    }

    @Test
    fun platformFailureIsSwallowedAsNoOp() {
        val platform = RecordingPlatformHaptic().apply { throwOnFeedback = true }
        val haptics = SlideSpatialHaptics(platform)
        // None of the cues may propagate even when the haptic service throws.
        haptics.flip()
        haptics.laserLock()
        haptics.overtime()
        haptics.importDone()
        // The platform call was attempted for every cue and the throw was caught.
        assertEquals(4, platform.attempts)
        assertEquals(0, platform.calls.size)
    }

    @Test
    fun bridgeRoutesToAttachedPortAndResetsOnDetach() {
        val recording = RecordingHapticPort()
        SlideHapticBridge.attach(recording)
        try {
            SlideHapticBridge.flip()
            SlideHapticBridge.laserLock()
            SlideHapticBridge.overtime()
            SlideHapticBridge.importDone()
            assertEquals(listOf("flip", "laserLock", "overtime", "importDone"), recording.cues)
        } finally {
            SlideHapticBridge.detach(recording)
        }
        // After detach the bridge is the no-op delegate: safe calls, no recording.
        SlideHapticBridge.flip()
        SlideHapticBridge.importDone()
        assertEquals(listOf("flip", "laserLock", "overtime", "importDone"), recording.cues)
    }

    @Test
    fun detachDoesNotClobberNewerAttach() {
        val first = RecordingHapticPort()
        val second = RecordingHapticPort()
        SlideHapticBridge.attach(first)
        SlideHapticBridge.attach(second)
        SlideHapticBridge.detach(first) // stale detach must not reset the active delegate
        SlideHapticBridge.flip()
        assertEquals(listOf("flip"), second.cues)
        assertEquals(emptyList<String>(), first.cues)
        SlideHapticBridge.detach(second)
    }

    @Test
    fun zeroHoverBuzzConfigurationDisablesAllSystemHaptics() {
        val config = ZeroHoverBuzzHapticConfiguration
        assertEquals(HandControllerHapticType.None, config.hover)
        assertEquals(HandControllerHapticType.None, config.press)
        assertEquals(HandControllerHapticType.None, config.step)
        assertEquals(HandControllerHapticType.None, config.none)
    }
}
