package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.app.SlideSettings
import io.github.boulea7.slidespace.domain.FakeClock
import io.github.boulea7.slidespace.i18n.AppLanguage
import io.github.boulea7.slidespace.support.ManualDebouncer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** SettingsStore full-field round trip, bad-JSON default and debounce tests (WP4). */
class SettingsStoreTest {

    @get:Rule
    val tempFolder: TemporaryFolder = TemporaryFolder()

    private val clock = FakeClock(nowNanos = 0L, nowMillis = FIXED_EPOCH_MS)
    private lateinit var json: JsonAtomicStore

    @Before
    fun setUp() {
        json = JsonAtomicStore(tempFolder.newFolder("settings-root"), clock)
        json.ensureLayout()
    }

    @Test
    fun allFieldsRoundTrip() {
        val store = SettingsStore(json, clock, debouncer = null)
        val settings = SlideSettings(
            language = AppLanguage.EN,
            laserColorArgb = 0xFF0B6E6E,
            spotRadiusFraction = 0.2,
            timerTargetSeconds = 120,
            textScale = 1.15f,
            highContrast = true,
            reduceMotion = true,
            hapticsEnabled = false,
            subtitleEnabled = true,
            guideBarDismissed = true,
            onboardingDone = true,
        )

        store.save(settings)

        val loaded = store.load()
        assertEquals(AppLanguage.EN, loaded.language)
        assertEquals(0xFF0B6E6EL, loaded.laserColorArgb)
        assertEquals(0.2, loaded.spotRadiusFraction, 1e-12)
        assertEquals(120, loaded.timerTargetSeconds)
        assertEquals(1.15f, loaded.textScale, 1e-6f)
        assertTrue(loaded.highContrast)
        assertTrue(loaded.reduceMotion)
        assertFalse(loaded.hapticsEnabled)
        assertTrue(loaded.subtitleEnabled)
        assertTrue(loaded.guideBarDismissed)
        assertTrue(loaded.onboardingDone)

        val raw = File(json.rootDir, SettingsStore.SETTINGS_FILE).readText(Charsets.UTF_8)
        val root = org.json.JSONObject(raw)
        assertEquals(1, root.getInt("schemaVersion"))
        assertEquals("EN", root.getString("language"))
        assertEquals(0xFF0B6E6EL, root.getLong("laserColorArgb"))
        assertTrue(root.getBoolean("onboardingDone"))
    }

    @Test
    fun badJsonFallsBackToDefaults() {
        File(json.rootDir, SettingsStore.SETTINGS_FILE).writeText("{broken settings", Charsets.UTF_8)

        val store = SettingsStore(json, clock, debouncer = null)
        val loaded = store.load()

        assertEquals(SlideSettings(), loaded)
        // The corrupt file is isolated by the atomic recovery layer.
        assertTrue(
            File(json.rootDir, "${SettingsStore.SETTINGS_FILE}.corrupt-$FIXED_EPOCH_MS").isFile,
        )
    }

    @Test
    fun missingSettingsReturnsDefaults() {
        val store = SettingsStore(json, clock, debouncer = null)
        assertEquals(SlideSettings(), store.load())
    }

    @Test
    fun outOfRangeValuesAreNormalizedOnLoad() {
        // Persist raw out-of-contract values (as an older/hand-edited file).
        val raw = org.json.JSONObject()
            .put("schemaVersion", 1)
            .put("language", "ZH")
            .put("laserColorArgb", SlideSettings.DEFAULT_LASER_COLOR_ARGB)
            .put("spotRadiusFraction", 0.9)
            .put("timerTargetSeconds", 37)
            .put("textScale", 1.2)
            .put("hapticsEnabled", true)
            .toString()
        File(json.rootDir, SettingsStore.SETTINGS_FILE).writeText(raw, Charsets.UTF_8)

        val loaded = SettingsStore(json, clock, debouncer = null).load()
        assertEquals(SlideSettings.MAX_SPOT_RADIUS, loaded.spotRadiusFraction, 1e-9)
        assertEquals(35, loaded.timerTargetSeconds)
        assertEquals(1.15f, loaded.textScale, 1e-6f)
    }

    @Test
    fun debouncedSavesCoalesceToSingleWrite() {
        val debouncer = ManualDebouncer()
        val store = SettingsStore(json, clock, debouncer)

        repeat(10) { i ->
            store.save(SlideSettings(timerTargetSeconds = 60 + i * 5))
        }
        assertEquals(0, store.writeCount)

        debouncer.flushAll()

        assertEquals(1, store.writeCount)
        // Only the last settings value survives the coalesced write.
        assertEquals(105, store.load().timerTargetSeconds) // 60 + 9*5 = 105
    }

    @Test
    fun flushWritesPendingSettingsImmediately() {
        val debouncer = ManualDebouncer()
        val store = SettingsStore(json, clock, debouncer)

        store.save(SlideSettings(language = AppLanguage.EN, timerTargetSeconds = 90))
        store.flush()

        assertEquals(1, store.writeCount)
        assertEquals(AppLanguage.EN, store.load().language)
        assertEquals(90, store.load().timerTargetSeconds)
    }

    private companion object {
        const val FIXED_EPOCH_MS: Long = 1_700_000_000_000L
    }
}
