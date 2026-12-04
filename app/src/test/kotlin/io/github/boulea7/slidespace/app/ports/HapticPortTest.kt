package io.github.boulea7.slidespace.app.ports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP8 haptic seam contract: the recording fake captures the four cues and
 * [GatedHapticPort] forwards only while the settings switch is enabled. The
 * production assembly ships [NoopHapticPort] until the WP9 controller-haptic
 * wiring (no Vibrator permission).
 */
class HapticPortTest {

    @Test
    fun recordingPortCapturesAllFourCues() {
        val port = RecordingHapticPort()
        port.flip()
        port.laserLock()
        port.overtime()
        port.importDone()
        assertEquals(listOf("flip", "laserLock", "overtime", "importDone"), port.cues)
        port.reset()
        assertTrue(port.cues.isEmpty())
    }

    @Test
    fun gatedPortForwardsWhenEnabled() {
        val recording = RecordingHapticPort()
        val gated = GatedHapticPort(recording) { true }
        gated.flip()
        gated.laserLock()
        gated.overtime()
        gated.importDone()
        assertEquals(listOf("flip", "laserLock", "overtime", "importDone"), recording.cues)
    }

    @Test
    fun gatedPortSuppressesAllCuesWhenDisabled() {
        val recording = RecordingHapticPort()
        var enabled = false
        val gated = GatedHapticPort(recording) { enabled }
        gated.flip()
        gated.laserLock()
        gated.overtime()
        gated.importDone()
        assertTrue("no cue may fire while haptics disabled", recording.cues.isEmpty())

        enabled = true
        gated.flip()
        assertEquals(listOf("flip"), recording.cues)
    }

    @Test
    fun noopPortIsSafeToCall() {
        val port: HapticPort = NoopHapticPort
        port.flip()
        port.laserLock()
        port.overtime()
        port.importDone()
    }
}
