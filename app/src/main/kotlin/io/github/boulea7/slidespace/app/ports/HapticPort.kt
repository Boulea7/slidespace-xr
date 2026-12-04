package io.github.boulea7.slidespace.app.ports

/**
 * Haptic feedback seam for deliberate commit actions (WP8 defines the port and
 * the no-op; WP9 wires the real PICO controller haptic via the Spatial haptic
 * API — no android Vibrator and therefore no VIBRATE permission).
 *
 * The four cues map to the P0 interaction moments:
 * - [flip]: a page turn committed via any channel (keyboard / pointer / gaze);
 * - [laserLock]: the L hold / laser tool is engaged;
 * - [overtime]: the per-page timer crosses its target;
 * - [importDone]: an import job finishes and the deck session opens.
 *
 * Callers gate every cue on `SlideSettings.hapticsEnabled` (the Settings
 * switch); [GatedHapticPort] centralises that check.
 */
interface HapticPort {
    fun flip()
    fun laserLock()
    fun overtime()
    fun importDone()
}

/** Default no-op implementation used by JVM tests and until WP9 wires hardware. */
object NoopHapticPort : HapticPort {
    override fun flip() = Unit
    override fun laserLock() = Unit
    override fun overtime() = Unit
    override fun importDone() = Unit
}

/**
 * Wraps a [delegate] and only forwards cues when [isEnabled] returns true
 * (bound to the live `SlideSettings.hapticsEnabled` at the call site).
 */
class GatedHapticPort(
    private val delegate: HapticPort,
    private val isEnabled: () -> Boolean,
) : HapticPort {
    override fun flip() { if (isEnabled()) delegate.flip() }
    override fun laserLock() { if (isEnabled()) delegate.laserLock() }
    override fun overtime() { if (isEnabled()) delegate.overtime() }
    override fun importDone() { if (isEnabled()) delegate.importDone() }
}

/** Recording fake for unit tests. */
class RecordingHapticPort : HapticPort {
    val cues: MutableList<String> = mutableListOf()
    override fun flip() { cues += "flip" }
    override fun laserLock() { cues += "laserLock" }
    override fun overtime() { cues += "overtime" }
    override fun importDone() { cues += "importDone" }
    fun reset() = cues.clear()
}
