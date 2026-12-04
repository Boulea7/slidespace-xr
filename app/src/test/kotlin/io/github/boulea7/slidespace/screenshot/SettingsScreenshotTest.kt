package io.github.boulea7.slidespace.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import io.github.boulea7.slidespace.i18n.EnCopy
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.LegalDocs
import io.github.boulea7.slidespace.ui.LegalScreen
import io.github.boulea7.slidespace.support.SourceFiles
import io.github.boulea7.slidespace.ui.settings.SettingsSubwindowContent
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * WP8 Settings Subwindow visual gate at the frozen 380dp width and a tall
 * 1480dp host (760x2960 px) so every group (language segmented + hint,
 * laser swatches, spot/timer sliders, text-scale segmented, three switches,
 * clear-all, About rows + repository) is rendered without scroll clipping.
 * The English fixture additionally exercises the opaque high-contrast panel
 * and the amber laser selection. A third frame renders the bundled privacy
 * Legal reader using the source-tree asset loader (deterministic on the JVM).
 *
 * The gradient host simulates the Spatial window material behind the rounded
 * 380dp panel so the corner radii never composite over transparency.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PresenterScreenFixtures.SETTINGS_QUALIFIERS, application = Application::class)
class SettingsScreenshotTest {

    @Test
    fun realSettingsChinese() {
        ScreenshotCapture.capture(
            fileName = "real-settings-zh.png",
            expectedWidthPx = PresenterScreenFixtures.SETTINGS_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.SETTINGS_HEIGHT_PX,
        ) {
            SettingsHost {
                SettingsSubwindowContent(
                    state = PresenterScreenFixtures.settingsZh(),
                    copy = ZhCopy,
                    onDispatch = {},
                    onClose = {},
                    onOpenLegal = {},
                    onOpenRepository = {},
                )
            }
        }
    }

    @Test
    fun realSettingsEnglish() {
        ScreenshotCapture.capture(
            fileName = "real-settings-en.png",
            expectedWidthPx = PresenterScreenFixtures.SETTINGS_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.SETTINGS_HEIGHT_PX,
        ) {
            SettingsHost {
                SettingsSubwindowContent(
                    state = PresenterScreenFixtures.settingsEn(),
                    copy = EnCopy,
                    onDispatch = {},
                    onClose = {},
                    onOpenLegal = {},
                    onOpenRepository = {},
                )
            }
        }
    }

    @Test
    @Config(qualifiers = LEGAL_QUALIFIERS, application = Application::class)
    fun realLegalPrivacyChinese() {
        ScreenshotCapture.capture(
            fileName = "real-legal-privacy-zh.png",
            expectedWidthPx = PresenterScreenFixtures.SETTINGS_WIDTH_PX,
            expectedHeightPx = LEGAL_HEIGHT_PX,
        ) {
            SettingsHost {
                LegalScreen(
                    copy = ZhCopy,
                    onClose = {},
                    initialDocId = LegalDocs.PRIVACY,
                    loader = { assetPath ->
                        SourceFiles.mainFile("assets/$assetPath").readText(Charsets.UTF_8)
                    },
                )
            }
        }
    }

    @Composable
    private fun SettingsHost(content: @Composable () -> Unit) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(SlideTokens.Paper1, SlideTokens.Paper0))),
        ) {
            content()
        }
    }

    companion object {
        // The bundled bilingual privacy document is longer than the 1480dp
        // settings host; use a tall qualifier so the whole policy renders in
        // one frame with no half-cut last line at the scroll fold.
        const val LEGAL_QUALIFIERS: String = "w380dp-h3600dp-xhdpi"
        const val LEGAL_HEIGHT_PX: Int = 3600 * 2
    }
}
