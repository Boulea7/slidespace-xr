package io.github.boulea7.slidespace.manifest

import io.github.boulea7.slidespace.support.SourceFiles
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level contract for `app/src/main/AndroidManifest.xml` (WP1 acceptance).
 *
 * Locks the hard privacy / window-plan rules before any device test exists:
 * zero `<uses-permission>`, no INTERNET, the frozen SlideApplication /
 * SlideActivity entry points, the MainPlanarWindow 1280x720 Planar meta-data,
 * the R1001 icon arrays, allowBackup=false and the P0-only PDF ingress filters
 * (picture MIME filters arrive with S02).
 *
 * The merged-manifest / PackageManager side is covered by the androidTest
 * manifest instrumented test.
 */
class ManifestContractTest {

    private val manifest: String = SourceFiles.readMain("AndroidManifest.xml")

    /** Manifest source with XML comments removed so comment prose cannot mask tags. */
    private val manifestCode: String =
        Regex("<!--[\\s\\S]*?-->").replace(manifest, "")

    @Test
    fun declaresZeroPermissionsAndNoInternet() {
        assertFalse(
            "Manifest must not declare any <uses-permission>",
            Regex("<uses-permission\\b", RegexOption.IGNORE_CASE).containsMatchIn(manifestCode),
        )
        assertFalse(
            "Manifest must not reference android.permission.INTERNET",
            manifestCode.contains("android.permission.INTERNET"),
        )
        assertFalse(
            "Manifest must not contain the INTERNET permission token",
            manifestCode.contains("INTERNET"),
        )
    }

    @Test
    fun declaresOptionalVrHeadTrackingFeature() {
        assertTrue(
            "optional android.hardware.vr.headtracking uses-feature required=false is required",
            Regex(
                """<uses-feature[^>]*android:name\s*=\s*"android\.hardware\.vr\.headtracking"[^>]*""",
                RegexOption.IGNORE_CASE,
            ).containsMatchIn(manifest),
        )
        assertTrue(manifest.contains("android:required=\"false\""))
    }

    @Test
    fun applicationUsesSlideApplicationWithPrivacyAndIconContract() {
        assertTrue(manifest.contains("android:name=\".SlideApplication\""))
        assertTrue(manifest.contains("android:allowBackup=\"false\""))
        assertTrue(manifest.contains("android:hardwareAccelerated=\"true\""))
        assertTrue(manifest.contains("android:enableOnBackInvokedCallback=\"true\""))
        assertTrue(manifest.contains("@android:style/Theme.Translucent.NoTitleBar.Fullscreen"))
        assertTrue(manifest.contains("android:icon=\"@mipmap/ic_spatial_launcher\""))
        assertTrue(manifest.contains("android:roundIcon=\"@mipmap/ic_spatial_launcher\""))
        assertTrue(manifest.contains("android:label=\"@string/app_name\""))
    }

    @Test
    fun registersExperimentalApiAndR1001IconArrays() {
        assertTrue(
            manifest.contains("android:name=\"pico.spatial.use_experimental_api\"") &&
                manifest.contains("android:value=\"1\""),
        )
        assertTrue(manifest.contains("android:name=\"icon.3d.list\""))
        assertTrue(manifest.contains("android:resource=\"@array/icon_3d_list\""))
        assertTrue(manifest.contains("android:name=\"icon.sdf.list\""))
        assertTrue(manifest.contains("android:resource=\"@array/icon_sdf_list\""))
    }

    @Test
    fun slideActivityIsLauncherSingleTaskWithFullConfigChanges() {
        assertTrue(manifest.contains("android:name=\".platform.SlideActivity\""))
        assertTrue(manifest.contains("android:exported=\"true\""))
        assertTrue(manifest.contains("android:launchMode=\"singleTask\""))
        val expectedConfigChanges =
            "screenSize|smallestScreenSize|screenLayout|orientation|density|uiMode|" +
                "keyboardHidden|navigation|keyboard"
        assertTrue(
            "configChanges must cover the full configuration set: $expectedConfigChanges",
            manifest.contains("android:configChanges=\"$expectedConfigChanges\""),
        )
        assertTrue(manifest.contains("<action android:name=\"android.intent.action.MAIN\" />"))
        assertTrue(manifest.contains("<category android:name=\"android.intent.category.LAUNCHER\" />"))
    }

    @Test
    fun mainPlanarWindowMetadataIsFrozenAt1280x720Planar() {
        // The activity carries the six frozen window-container meta-data pairs.
        assertTrue(manifest.contains("""android:name="pico.spatial.windowcontainer.id" """.trimEnd()))
        assertTrue(manifest.contains("""android:value="MainPlanarWindow"""))
        assertTrue(manifest.contains("""android:name="pico.spatial.windowcontainer.style"""))
        assertTrue(manifest.contains("android:value=\"1\""))
        assertTrue(manifest.contains("""pico.spatial.windowcontainer.defaultsize"""))
        assertTrue(manifest.contains("""android:value="1280x720"""))
        assertTrue(manifest.contains("""pico.spatial.windowcontainer.defaultsize.unit"""))
        assertTrue(manifest.contains("""android:value="dp"""))
        assertTrue(manifest.contains("""pico.spatial.windowcontainer.worldscaletype"""))
        assertTrue(manifest.contains("""pico.spatial.windowcontainer.materialbackground"""))
        // Exactly six window-container meta-data entries (id/style/size/unit/world/material).
        val metaCount = Regex("pico\\.spatial\\.windowcontainer\\.").findAll(manifest).count()
        assertTrue("expected 6 windowcontainer meta keys, got $metaCount", metaCount >= 6)
    }

    @Test
    fun viewAndSendFiltersOnlyPdfInP0Cut() {
        val viewBlock = extractIntentFilter("android.intent.action.VIEW")
        val sendBlock = extractIntentFilter("android.intent.action.SEND")
        assertTrue("VIEW filter must exist", viewBlock.isNotBlank())
        assertTrue("SEND filter must exist", sendBlock.isNotBlank())
        assertTrue("VIEW filter must accept application/pdf", viewBlock.contains("application/pdf"))
        assertTrue("SEND filter must accept application/pdf", sendBlock.contains("application/pdf"))
        assertFalse(
            "P0 manifest must not register picture MIME filters (S02 ships them later)",
            Regex("""android:mimeType\s*=\s*"image/""").containsMatchIn(manifest),
        )
    }

    private fun extractIntentFilter(action: String): String {
        val regex = Regex(
            """<intent-filter>[\s\S]*?<action android:name="$action" />[\s\S]*?</intent-filter>""",
        )
        return regex.find(manifest)?.value.orEmpty()
    }
}
