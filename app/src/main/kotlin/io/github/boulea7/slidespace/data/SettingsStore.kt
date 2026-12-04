package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.app.SlideSettings
import io.github.boulea7.slidespace.app.ports.Debouncer
import io.github.boulea7.slidespace.app.ports.SettingsPort
import io.github.boulea7.slidespace.domain.Clock
import io.github.boulea7.slidespace.i18n.AppLanguage
import org.json.JSONObject
import java.io.File

/**
 * Global settings store at `<root>/settings.json` (SPEC 5.4 / WP4). All
 * [SlideSettings] fields are persisted with `schemaVersion:1`, including
 * `language` (zh/en enum name), `laserColorArgb` as a JSON Long and the
 * `guideBarDismissed` / `onboardingDone` flags.
 *
 * Writes go through [JsonAtomicStore.writeRawAtomic] (tmp + fsync + `.bak`
 * + rename). When a [Debouncer] is supplied, [save] coalesces bursts for
 * 500 ms (the controller also debounces at its layer); with no debouncer
 * (tests / simple wiring) every save is immediate. A missing or corrupt file
 * yields the normalized default settings.
 */
class SettingsStore(
    private val json: JsonAtomicStore,
    private val clock: Clock,
    private val debouncer: Debouncer? = null,
) : SettingsPort {

    /** Number of atomic writes performed (tests/diagnostics). */
    @Volatile
    var writeCount: Int = 0
        private set

    private var pending: SlideSettings? = null

    override fun load(): SlideSettings {
        val text = json.readRawWithRecovery(settingsFile()) ?: return SlideSettings()
        return parse(text) ?: SlideSettings()
    }

    override fun save(settings: SlideSettings) {
        val normalized = settings.normalized()
        pending = normalized
        val debounce = debouncer
        if (debounce == null) {
            writeNow(normalized)
        } else {
            debounce.schedule(SETTINGS_KEY, DEBOUNCE_MS) {
                writeNow(pending ?: normalized)
            }
        }
    }

    /** Force an immediate write of the latest pending settings. */
    fun flush() {
        pending?.let { writeNow(it) }
    }

    private fun writeNow(settings: SlideSettings) {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("language", settings.language.name)
        root.put("laserColorArgb", settings.laserColorArgb)
        root.put("spotRadiusFraction", settings.spotRadiusFraction)
        root.put("timerTargetSeconds", settings.timerTargetSeconds)
        // org.json has no Float overload; persist as double and read back to Float.
        root.put("textScale", settings.textScale.toDouble())
        root.put("highContrast", settings.highContrast)
        root.put("reduceMotion", settings.reduceMotion)
        root.put("hapticsEnabled", settings.hapticsEnabled)
        root.put("subtitleEnabled", settings.subtitleEnabled)
        root.put("guideBarDismissed", settings.guideBarDismissed)
        root.put("onboardingDone", settings.onboardingDone)
        root.put("veilRiskAcknowledged", settings.veilRiskAcknowledged)
        root.put("updatedAtEpochMs", clock.currentTimeMillis())
        json.writeRawAtomic(settingsFile(), root.toString())
        writeCount++
    }

    private fun parse(text: String): SlideSettings? {
        return try {
            val root = JSONObject(text)
            if (root.optInt("schemaVersion", 0) != SCHEMA_VERSION) return null
            val language = runCatching {
                AppLanguage.valueOf(root.optString("language", AppLanguage.ZH.name))
            }.getOrDefault(AppLanguage.ZH)
            SlideSettings(
                language = language,
                laserColorArgb = root.optLong(
                    "laserColorArgb",
                    SlideSettings.DEFAULT_LASER_COLOR_ARGB,
                ),
                spotRadiusFraction = root.optDouble(
                    "spotRadiusFraction",
                    SlideSettings.DEFAULT_SPOT_RADIUS,
                ),
                timerTargetSeconds = root.optInt(
                    "timerTargetSeconds",
                    SlideSettings.DEFAULT_TIMER_TARGET_SECONDS,
                ),
                textScale = root.optDouble(
                    "textScale",
                    SlideSettings.DEFAULT_TEXT_SCALE.toDouble(),
                ).toFloat(),
                highContrast = root.optBoolean("highContrast", false),
                reduceMotion = root.optBoolean("reduceMotion", false),
                hapticsEnabled = root.optBoolean("hapticsEnabled", true),
                subtitleEnabled = root.optBoolean("subtitleEnabled", false),
                guideBarDismissed = root.optBoolean("guideBarDismissed", false),
                onboardingDone = root.optBoolean("onboardingDone", false),
                // schemaVersion stays 1: missing key on older files defaults to
                // false, so the first blank-veil use shows the risk row.
                veilRiskAcknowledged = root.optBoolean("veilRiskAcknowledged", false),
            ).normalized()
        } catch (failure: Exception) {
            null
        }
    }

    private fun settingsFile(): File = File(json.rootDir, SETTINGS_FILE)

    companion object {
        const val SCHEMA_VERSION: Int = 1
        const val SETTINGS_FILE: String = "settings.json"
        const val SETTINGS_KEY: String = "settings-file"
        const val DEBOUNCE_MS: Long = 500L
    }
}
