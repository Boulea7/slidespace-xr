package io.github.boulea7.slidespace

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * WP1 instrumented smoke test (compiled by `assembleDebugAndroidTest`; run on
 * a PICO Space Pro / API 35 emulator in later packages). The full merged-
 * manifest / PdfRenderer / import device suites arrive with WP3/WP4/WP10.
 */
@RunWith(AndroidJUnit4::class)
class SlideManifestInstrumentedTest {

    @Test
    fun applicationPackageIsFrozen() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals("io.github.boulea7.slidespace", context.packageName)
    }

    @Test
    fun launcherActivityIsResolvable() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        assertNotNull("launcher intent for ${context.packageName} must resolve", intent)
    }
}
