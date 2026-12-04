package io.github.boulea7.slidespace.legal

import io.github.boulea7.slidespace.support.SourceFiles
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * WP8 in-app legal bundle contract: the three documents referenced by
 * [io.github.boulea7.slidespace.ui.LegalDocs] must exist under
 * `app/src/main/assets/legal/` and carry the frozen publisher / repository /
 * privacy / contact facts. No asset may contain a double-brace template token
 * (the repo-wide placeholder grep gate).
 */
class LegalAssetsTest {

    @Test
    fun legalAssetsExistAndAreNonEmpty() {
        listOf("legal/MIT.txt", "legal/privacy.md", "legal/third_party.md").forEach { relative ->
            val file = SourceFiles.mainFile("assets/$relative")
            assertTrue("legal asset missing: ${file.absolutePath}", file.isFile)
            assertTrue("legal asset empty: $relative", file.readText(Charsets.UTF_8).length > 200)
        }
    }

    @Test
    fun privacyAssetCarriesPublisherUrlsAndNoPermissionStatement() {
        val privacy = SourceFiles.mainFile("assets/legal/privacy.md").readText(Charsets.UTF_8)
        assertTrue(privacy.contains("Boulea7"))
        assertTrue(privacy.contains("https://github.com/Boulea7/slidespace-xr/issues"))
        assertTrue(
            privacy.contains("https://github.com/Boulea7/slidespace-xr/blob/main/PRIVACY.md"),
        )
        assertTrue(privacy.contains("INTERNET"))
        assertTrue(privacy.contains("MIT"))
    }

    @Test
    fun mitAndThirdPartyAssetsNameTheProjectAndLicence() {
        val mit = SourceFiles.mainFile("assets/legal/MIT.txt").readText(Charsets.UTF_8)
        assertTrue(mit.contains("MIT License"))
        assertTrue(mit.contains("Boulea7"))

        val thirdParty = SourceFiles.mainFile("assets/legal/third_party.md").readText(Charsets.UTF_8)
        assertTrue(thirdParty.contains("SlideSpace"))
        assertTrue(thirdParty.contains("MIT"))
        assertTrue(thirdParty.contains("PICO Spatial SDK"))
    }

    @Test
    fun noLegalAssetContainsDoubleBraces() {
        // Build the token from chars so this source file itself stays free of
        // the literal placeholder sequence scanned by the repo-wide grep gate.
        val doubleBrace = "{" + "{"
        val doubleClose = "}" + "}"
        SourceFiles.mainFile("assets/legal").listFiles { file -> file.isFile }?.forEach { file: File ->
            val text = file.readText(Charsets.UTF_8)
            assertTrue("${file.name} contains a double-brace token", !text.contains(doubleBrace))
            assertTrue("${file.name} contains a double-close token", !text.contains(doubleClose))
        }
    }
}
