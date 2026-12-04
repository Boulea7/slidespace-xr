package io.github.boulea7.slidespace.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import io.github.boulea7.slidespace.app.ConfirmRequest
import io.github.boulea7.slidespace.app.ports.NoopHapticPort
import io.github.boulea7.slidespace.i18n.EnCopy
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.components.ConfirmCard
import io.github.boulea7.slidespace.ui.components.SlideGlassButton
import io.github.boulea7.slidespace.ui.components.SlideIconButton
import io.github.boulea7.slidespace.ui.components.SlidePrimaryButton
import io.github.boulea7.slidespace.ui.components.SlideSwitchRow
import io.github.boulea7.slidespace.ui.components.SlideIcons
import io.github.boulea7.slidespace.ui.presenter.TimerCard
import io.github.boulea7.slidespace.ui.settings.SettingsSubwindowContent

/**
 * WP9 aggregate leaf sheet (SPEC §11.2 `SlideLeafScreenshotTest`): renders the
 * REAL plain Compose leaf trees that the store detail pipeline and visual
 * review rely on — the frozen token palette, the UiKit button/switch family in
 * zh and en, the ClearAll ConfirmCard, the overtime TimerCard and the full
 * Settings groups in zh/en. No Spatial container is rendered.
 *
 * Outputs (`store.screens.dir`):
 *  - real-leaf-tokens.png            token colour sheet (1800x2400)
 *  - real-leaf-uikit-zh.png / -en.png (1520x1120)
 *  - real-leaf-confirm-zh.png        (1120x920)
 *  - real-leaf-timer-overtime-zh.png (880x640)
 *  - real-leaf-settings-zh.png / -en.png (760x2960)
 *
 * Every frame passes [ScreenshotCapture]'s presence/size/variance/near-black
 * gates and is opened for visual inspection.
 */
@RunWith(RobolectricTestRunner::class)
class SlideLeafScreenshotTest {

    @Test
    @Config(qualifiers = TOKENS_QUALIFIERS, application = Application::class)
    fun tokenPalette() {
        ScreenshotCapture.capture(
            fileName = "real-leaf-tokens.png",
            expectedWidthPx = TOKENS_WIDTH_PX,
            expectedHeightPx = TOKENS_HEIGHT_PX,
        ) {
            TokenPaletteSheet()
        }
    }

    @Test
    @Config(qualifiers = UIKIT_QUALIFIERS, application = Application::class)
    fun uiKitChinese() {
        ScreenshotCapture.capture(
            fileName = "real-leaf-uikit-zh.png",
            expectedWidthPx = UIKIT_WIDTH_PX,
            expectedHeightPx = UIKIT_HEIGHT_PX,
        ) {
            UiKitSheet(copy = ZhCopy)
        }
    }

    @Test
    @Config(qualifiers = UIKIT_QUALIFIERS, application = Application::class)
    fun uiKitEnglish() {
        ScreenshotCapture.capture(
            fileName = "real-leaf-uikit-en.png",
            expectedWidthPx = UIKIT_WIDTH_PX,
            expectedHeightPx = UIKIT_HEIGHT_PX,
        ) {
            UiKitSheet(copy = EnCopy)
        }
    }

    @Test
    @Config(qualifiers = PresenterScreenFixtures.CONFIRM_QUALIFIERS, application = Application::class)
    fun confirmCardChinese() {
        ScreenshotCapture.capture(
            fileName = "real-leaf-confirm-zh.png",
            expectedWidthPx = PresenterScreenFixtures.CONFIRM_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.CONFIRM_HEIGHT_PX,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(SlideTokens.Paper1, SlideTokens.Paper0)))
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                ConfirmCard(
                    confirm = ConfirmRequest.ClearAllData,
                    copy = ZhCopy,
                    onConfirm = {},
                    onCancel = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    @Test
    @Config(qualifiers = PresenterScreenFixtures.TIMER_QUALIFIERS, application = Application::class)
    fun timerCardOvertimeChinese() {
        ScreenshotCapture.capture(
            fileName = "real-leaf-timer-overtime-zh.png",
            expectedWidthPx = PresenterScreenFixtures.TIMER_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.TIMER_HEIGHT_PX,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(SlideTokens.Paper1, SlideTokens.Paper0)))
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                TimerCard(
                    state = PresenterScreenFixtures.overtimeTimerZh(),
                    copy = ZhCopy,
                    onDispatch = {},
                    modifier = Modifier.fillMaxWidth(),
                    haptics = NoopHapticPort,
                    hapticsEnabled = false,
                )
            }
        }
    }

    @Test
    @Config(qualifiers = PresenterScreenFixtures.SETTINGS_QUALIFIERS, application = Application::class)
    fun settingsGroupsChinese() {
        ScreenshotCapture.capture(
            fileName = "real-leaf-settings-zh.png",
            expectedWidthPx = PresenterScreenFixtures.SETTINGS_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.SETTINGS_HEIGHT_PX,
        ) {
            SettingsLeafHost {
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
    @Config(qualifiers = PresenterScreenFixtures.SETTINGS_QUALIFIERS, application = Application::class)
    fun settingsGroupsEnglish() {
        ScreenshotCapture.capture(
            fileName = "real-leaf-settings-en.png",
            expectedWidthPx = PresenterScreenFixtures.SETTINGS_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.SETTINGS_HEIGHT_PX,
        ) {
            SettingsLeafHost {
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
}

@Composable
private fun SettingsLeafHost(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SlideTokens.Paper1, SlideTokens.Paper0))),
    ) {
        content()
    }
}

/** Token colour sheet: every frozen SlideTokens colour with its name and hex. */
@Composable
private fun TokenPaletteSheet() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SlideTokens.Paper1)
            .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "SlideSpace tokens",
            fontSize = 26.sp,
            fontWeight = SlideTokens.WeightBold,
            color = SlideTokens.BrandInk,
        )
        TOKEN_ROWS.chunked(3).forEach { rowTokens ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                rowTokens.forEach { token ->
                    TokenSwatch(token = token, modifier = Modifier.weight(1f))
                }
                repeat(3 - rowTokens.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

private data class TokenEntry(val name: String, val hex: String, val color: Color)

private val TOKEN_ROWS: List<TokenEntry> = listOf(
    TokenEntry("Paper0", "#F2F7F7", SlideTokens.Paper0),
    TokenEntry("Paper1", "#F8FCFC", SlideTokens.Paper1),
    TokenEntry("Paper2", "#FFFFFF", SlideTokens.Paper2),
    TokenEntry("CanvasPaper", "#FFFFFF", SlideTokens.CanvasPaper),
    TokenEntry("Ink1", "#172A28", SlideTokens.Ink1),
    TokenEntry("Ink2", "#3A4F4C", SlideTokens.Ink2),
    TokenEntry("Ink3", "#5F726F", SlideTokens.Ink3),
    TokenEntry("BrandInk", "#0B534D", SlideTokens.BrandInk),
    TokenEntry("BrandInkStrong", "#083F3B", SlideTokens.BrandInkStrong),
    TokenEntry("InkOnBrand", "#FFFFFF", SlideTokens.InkOnBrand),
    TokenEntry("BrandSoft", "#1F0B534D", SlideTokens.BrandSoft),
    TokenEntry("LaserCyan", "#12B5AC", SlideTokens.LaserCyan),
    TokenEntry("LaserCyanInk", "#0B6E69", SlideTokens.LaserCyanInk),
    TokenEntry("LaserCyanGlow", "#37E0D6", SlideTokens.LaserCyanGlow),
    TokenEntry("LaserRed", "#D24B5E", SlideTokens.LaserRed),
    TokenEntry("LaserRedInk", "#A83346", SlideTokens.LaserRedInk),
    TokenEntry("LaserAmber", "#B97E1F", SlideTokens.LaserAmber),
    TokenEntry("LaserAmberInk", "#8A5A12", SlideTokens.LaserAmberInk),
    TokenEntry("Success", "#3F7A5B", SlideTokens.Success),
    TokenEntry("OvertimeRed", "#D24B5E", SlideTokens.OvertimeRed),
    TokenEntry("GlassWindow", "#E8FFFFFF", SlideTokens.GlassWindow),
    TokenEntry("GlassStrong", "#F5FFFFFF", SlideTokens.GlassStrong),
    TokenEntry("GlassCard", "#CCFFFFFF", SlideTokens.GlassCard),
    TokenEntry("GlassPlate", "#99FFFFFF", SlideTokens.GlassPlate),
    TokenEntry("GlassPill", "#B3FFFFFF", SlideTokens.GlassPill),
    TokenEntry("GlassInput", "#D9FFFFFF", SlideTokens.GlassInput),
    TokenEntry("BlankVeilFill", "#D1FFFFFF", SlideTokens.BlankVeilFill),
    TokenEntry("SpotOutsideGlass", "#8CF4F6FA", SlideTokens.SpotOutsideGlass),
    TokenEntry("Hairline", "#140B3F3B", SlideTokens.Hairline),
    TokenEntry("HairlineStrong", "#260B3F3B", SlideTokens.HairlineStrong),
)

@Composable
private fun TokenSwatch(token: TokenEntry, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(SlideTokens.RadiusRow))
            .background(SlideTokens.GlassCard)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(token.color)
                .border(
                    width = 1.dp,
                    color = SlideTokens.HairlineStrong,
                    shape = RoundedCornerShape(12.dp),
                ),
        )
        Column {
            Text(
                text = token.name,
                fontSize = SlideTokens.MetaSize,
                fontWeight = SlideTokens.WeightSemibold,
                color = SlideTokens.Ink1,
                maxLines = 1,
            )
            Text(
                text = token.hex,
                fontSize = SlideTokens.CaptionSize,
                fontWeight = SlideTokens.WeightMedium,
                color = SlideTokens.Ink3,
                maxLines = 1,
            )
        }
    }
}

/** UiKit family sheet: primary/glass buttons, icon buttons, switches (zh/en). */
@Composable
private fun UiKitSheet(copy: SlideCopy) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SlideTokens.Paper1, SlideTokens.Paper0)))
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            text = copy.settingsDisplay,
            fontSize = SlideTokens.SectionSize,
            fontWeight = SlideTokens.WeightBold,
            color = SlideTokens.BrandInk,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            SlidePrimaryButton(
                text = copy.confirm,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
            SlideGlassButton(
                text = copy.cancel,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            SlidePrimaryButton(
                text = copy.nextPage,
                leadingIcon = SlideIcons.Next,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
            SlideGlassButton(
                text = copy.close,
                leadingIcon = SlideIcons.Close,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SlideIconButton(
                icon = SlideIcons.Laser,
                contentDescription = copy.laserTool,
                selected = true,
                onClick = {},
            )
            SlideIconButton(
                icon = SlideIcons.Spotlight,
                contentDescription = copy.spotlightTool,
                selected = false,
                onClick = {},
            )
            SlideIconButton(
                icon = SlideIcons.Gear,
                contentDescription = copy.navSettings,
                onClick = {},
            )
            SlideIconButton(
                icon = SlideIcons.Timer,
                contentDescription = copy.timerA11y,
                onClick = {},
            )
            SlideIconButton(
                icon = SlideIcons.Trash,
                contentDescription = copy.settingsClearData,
                onClick = {},
            )
        }
        SlideSwitchRow(
            label = copy.settingsHaptics,
            checked = true,
            onCheckedChange = {},
        )
        SlideSwitchRow(
            label = copy.settingsHighContrast,
            checked = false,
            onCheckedChange = {},
        )
    }
}

private const val TOKENS_QUALIFIERS: String = "w900dp-h1200dp-xhdpi"
private const val TOKENS_WIDTH_PX: Int = 900 * 2
private const val TOKENS_HEIGHT_PX: Int = 1200 * 2

private const val UIKIT_QUALIFIERS: String = "w760dp-h560dp-xhdpi"
private const val UIKIT_WIDTH_PX: Int = 760 * 2
private const val UIKIT_HEIGHT_PX: Int = 560 * 2
