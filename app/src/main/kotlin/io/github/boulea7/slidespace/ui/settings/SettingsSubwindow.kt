package io.github.boulea7.slidespace.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.app.ConfirmRequest
import io.github.boulea7.slidespace.app.PointerTool
import io.github.boulea7.slidespace.app.SlideIntent
import io.github.boulea7.slidespace.app.SlideSettings
import io.github.boulea7.slidespace.app.SlideState
import io.github.boulea7.slidespace.i18n.AppLanguage
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface
import io.github.boulea7.slidespace.ui.LegalDoc
import io.github.boulea7.slidespace.ui.LegalDocs
import io.github.boulea7.slidespace.ui.LegalScreen
import io.github.boulea7.slidespace.ui.RepositoryRow
import io.github.boulea7.slidespace.ui.components.ConfirmCard
import io.github.boulea7.slidespace.ui.components.SlideIconButton
import io.github.boulea7.slidespace.ui.components.SlideIcons
import io.github.boulea7.slidespace.ui.components.SlideSectionTitle
import io.github.boulea7.slidespace.ui.components.SlideSegmented
import io.github.boulea7.slidespace.ui.components.SlideSliderRow
import io.github.boulea7.slidespace.ui.components.SlideSwitchRow
import io.github.boulea7.slidespace.ui.components.slideControlFocusReport
import io.github.boulea7.slidespace.ui.input.LocalSlideKeyContext
import io.github.boulea7.slidespace.ui.input.SlideKeyContext
import io.github.boulea7.slidespace.ui.input.slideKeyPreview
import kotlin.math.roundToInt

/**
 * W1-hosted 380dp Settings Subwindow inner tree (WP8 / S12–S15). Pure Compose:
 * SlideRoot hosts it inside the Spatial `Subwindow(Right, focusable=true)` and
 * Roborazzi renders this same composable at `w380dp-...`.
 *
 * Every control writes through [onDispatch] with `UpdateSettings(...normalized())`
 * or `SetLanguage`; the controller persists settings debounced. The destructive
 * clear-all action only raises `ConfirmRequest.ClearAllData`; the panel swaps in
 * [ConfirmCard]. Legal entries open [LegalScreen] inside the same 380dp panel.
 */
@Composable
fun SettingsSubwindowContent(
    state: SlideState,
    copy: SlideCopy,
    onDispatch: (SlideIntent) -> Unit,
    onClose: () -> Unit,
    onOpenLegal: (LegalDoc) -> Unit,
    onOpenRepository: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val settings = state.settings
    Column(
        modifier = modifier
            .width(SlideTokens.SubwindowWidth)
            .fillMaxHeight()
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusWindow),
                fill = if (settings.highContrast) SlideTokens.GlassStrong else SlideTokens.GlassWindow,
                opaque = settings.highContrast,
            )
            .padding(SlideTokens.Space20)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space16),
    ) {
        // ---- Header ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space8),
        ) {
            Text(
                text = copy.settingsTitle,
                fontSize = SlideTokens.TitleSize,
                fontWeight = SlideTokens.WeightBold,
                color = SlideTokens.Ink1,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SlideIconButton(
                icon = SlideIcons.Close,
                contentDescription = copy.close,
                onClick = onClose,
                iconSize = 22,
            )
        }

        // ---- Language ----
        SettingsGroupCard {
            SlideSectionTitle(text = copy.settingsLanguage)
            SlideSegmented(
                options = listOf(AppLanguage.ZH, AppLanguage.EN),
                selected = state.language,
                onSelect = { language -> onDispatch(SlideIntent.SetLanguage(language)) },
                label = { language ->
                    if (language == AppLanguage.ZH) copy.languageSwitchTargetZh
                    else copy.languageSwitchTargetEn
                },
            )
            Text(
                text = copy.settingsLanguageHint,
                fontSize = SlideTokens.MetaSize,
                fontWeight = SlideTokens.WeightMedium,
                color = SlideTokens.Ink3,
                maxLines = 2,
            )
        }

        // ---- Display preferences ----
        SettingsGroupCard {
            SlideSectionTitle(text = copy.settingsDisplay)

            Text(
                text = copy.settingsLaserColor,
                fontSize = SlideTokens.BodySmSize,
                fontWeight = SlideTokens.WeightMedium,
                color = SlideTokens.Ink2,
                maxLines = 1,
            )
            LaserColorRow(
                selectedArgb = settings.laserColorArgb,
                onSelect = { argb ->
                    onDispatch(
                        SlideIntent.UpdateSettings(settings.copy(laserColorArgb = argb).normalized()),
                    )
                },
                copy = copy,
            )

            SlideSliderRow(
                label = copy.settingsSpotRadius,
                value = settings.spotRadiusFraction.toFloat(),
                range = SPOT_RANGE,
                step = SPOT_STEP,
                keyStep = SPOT_STEP,
                valueText = "${(settings.spotRadiusFraction * PERCENT_SCALE).roundToInt()}%",
                onValueChange = { value ->
                    onDispatch(
                        SlideIntent.UpdateSettings(
                            settings.copy(spotRadiusFraction = value.toDouble()).normalized(),
                        ),
                    )
                },
            )

            SlideSliderRow(
                label = copy.settingsTimerTarget,
                value = settings.timerTargetSeconds.toFloat(),
                range = TIMER_RANGE,
                step = TIMER_STEP_FLOAT,
                keyStep = TIMER_STEP_FLOAT,
                valueText = "${settings.timerTargetSeconds}s",
                onValueChange = { value ->
                    onDispatch(
                        SlideIntent.UpdateSettings(
                            settings.copy(timerTargetSeconds = value.roundToInt()).normalized(),
                        ),
                    )
                },
            )

            Text(
                text = copy.settingsTextScale,
                fontSize = SlideTokens.BodySmSize,
                fontWeight = SlideTokens.WeightMedium,
                color = SlideTokens.Ink2,
                maxLines = 1,
            )
            SlideSegmented(
                options = SlideSettings.ALLOWED_TEXT_SCALES,
                selected = settings.textScale,
                onSelect = { scale ->
                    onDispatch(SlideIntent.UpdateSettings(settings.copy(textScale = scale).normalized()))
                },
                label = { scale -> textScaleLabel(copy, scale) },
                // The English labels ("Standard" / "Extra large") are long for
                // three equal 380dp-panel segments; smaller type, tighter padding
                // and up to two wrapped lines keep every label fully visible.
                chipFontSize = SlideTokens.MetaSize,
                chipMaxLines = 2,
                chipHorizontalPadding = SlideTokens.Space12,
            )

            SlideSwitchRow(
                label = copy.settingsHighContrast,
                checked = settings.highContrast,
                onCheckedChange = { checked ->
                    onDispatch(SlideIntent.UpdateSettings(settings.copy(highContrast = checked).normalized()))
                },
            )
            SlideSwitchRow(
                label = copy.settingsReduceMotion,
                checked = settings.reduceMotion,
                onCheckedChange = { checked ->
                    onDispatch(SlideIntent.UpdateSettings(settings.copy(reduceMotion = checked).normalized()))
                },
            )
            SlideSwitchRow(
                label = copy.settingsHaptics,
                checked = settings.hapticsEnabled,
                onCheckedChange = { checked ->
                    onDispatch(SlideIntent.UpdateSettings(settings.copy(hapticsEnabled = checked).normalized()))
                },
            )
        }

        // ---- Data: destructive clear-all (opens the confirm card) ----
        ClearAllDataButton(label = copy.settingsClearData, onClick = {
            onDispatch(SlideIntent.ClearAllData)
        })

        // ---- About / legal / repository ----
        SettingsGroupCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SlideSectionTitle(text = copy.about, modifier = Modifier.weight(1f))
                Text(
                    text = io.github.boulea7.slidespace.ui.SLIDESPACE_VERSION,
                    fontSize = SlideTokens.MetaSize,
                    fontWeight = SlideTokens.WeightMedium,
                    color = SlideTokens.Ink3,
                    maxLines = 1,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(SlideTokens.RadiusRow))
                    .background(SlideTokens.GlassPlate),
            ) {
                AboutLegalRow(label = copy.aboutLicense, onClick = { onOpenLegal(LegalDocs.MIT_DOC) })
                SettingsDivider()
                AboutLegalRow(label = copy.aboutPrivacy, onClick = { onOpenLegal(LegalDocs.PRIVACY_DOC) })
                SettingsDivider()
                AboutLegalRow(label = copy.aboutThirdParty, onClick = { onOpenLegal(LegalDocs.THIRD_PARTY_DOC) })
            }
            RepositoryRow(copy = copy, onClick = onOpenRepository)
        }
    }
}

/**
 * Panel-level router for the 380dp Subwindow: settings list, the ClearAllData
 * confirmation card and the in-app Legal reader are mutually exclusive full
 * panels. The Spatial [Subwindow] host always composes this one root.
 */
@Composable
fun SettingsSubwindowPanel(
    state: SlideState,
    copy: SlideCopy,
    onDispatch: (SlideIntent) -> Unit,
    onClose: () -> Unit,
    onOpenRepository: () -> Unit,
    onBack: () -> Unit = {},
    onTogglePresenter: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var legalDoc by remember { mutableStateOf<LegalDoc?>(null) }
    val keyContext = remember { SlideKeyContext() }
    CompositionLocalProvider(LocalSlideKeyContext provides keyContext) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .slideKeyPreview(
                    keyContext = keyContext,
                    currentPoint = { null },
                    currentTool = { PointerTool.NONE },
                    pageCount = { 0 },
                    dispatch = onDispatch,
                    onTogglePresenter = onTogglePresenter,
                    onOpenSettings = { onDispatch(SlideIntent.SetSettingsOpen(true)) },
                    onBack = onBack,
                    // The settings subwindow has no page context: page routes
                    // must never flip the background deck from this window.
                    deckActive = { false },
                ),
        ) {
            val doc = legalDoc
            val confirm = state.confirm
            when {
                doc != null -> LegalScreen(
                    copy = copy,
                    onClose = { legalDoc = null },
                    initialDocId = doc.id,
                    modifier = Modifier.fillMaxSize(),
                )

                confirm is ConfirmRequest.ClearAllData -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(SlideTokens.Space16),
                    contentAlignment = Alignment.Center,
                ) {
                    ConfirmCard(
                        confirm = confirm,
                        copy = copy,
                        onConfirm = { onDispatch(SlideIntent.Confirm) },
                        onCancel = { onDispatch(SlideIntent.CancelConfirm) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                else -> SettingsSubwindowContent(
                    state = state,
                    copy = copy,
                    onDispatch = onDispatch,
                    onClose = onClose,
                    onOpenLegal = { legalDoc = it },
                    onOpenRepository = onOpenRepository,
                )
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusPanel),
                fill = SlideTokens.GlassCard,
                elevation = SlideTokens.ShadowChromeElevation,
            )
            .padding(SlideTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
        content = content,
    )
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SlideTokens.Space16)
            .height(1.dp)
            .background(SlideTokens.HairlineStrong),
    )
}

@Composable
private fun AboutLegalRow(label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .slideControlFocusReport()
            .heightIn(min = SlideTokens.HitMin)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = SlideTokens.Space16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space8),
    ) {
        Text(
            text = label,
            fontSize = SlideTokens.BodySize,
            fontWeight = SlideTokens.WeightMedium,
            color = SlideTokens.Ink1,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = SlideIcons.Next,
            contentDescription = null,
            tint = SlideTokens.Ink3,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun ClearAllDataButton(label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .slideControlFocusReport()
            .heightIn(min = SlideTokens.HitMin)
            .clip(RoundedCornerShape(SlideTokens.RadiusControl))
            .background(SlideTokens.LaserRed.copy(alpha = DANGER_WASH_ALPHA))
            .border(
                width = 1.dp,
                color = SlideTokens.LaserRed.copy(alpha = DANGER_RIM_ALPHA),
                shape = RoundedCornerShape(SlideTokens.RadiusControl),
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = SlideTokens.Space20),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        Icon(
            imageVector = SlideIcons.Trash,
            contentDescription = null,
            tint = SlideTokens.LaserRedInk,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = label,
            fontSize = SlideTokens.BodySize,
            fontWeight = SlideTokens.WeightSemibold,
            color = SlideTokens.LaserRedInk,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LaserColorRow(
    selectedArgb: Long,
    onSelect: (Long) -> Unit,
    copy: SlideCopy,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        LaserColorSwatch(
            color = SlideTokens.LaserCyan,
            argb = LASER_CYAN_ARGB,
            label = copy.laserColorCyan,
            selected = selectedArgb == LASER_CYAN_ARGB,
            onSelect = onSelect,
            modifier = Modifier.weight(1f),
        )
        LaserColorSwatch(
            color = SlideTokens.LaserRed,
            argb = LASER_RED_ARGB,
            label = copy.laserColorRed,
            selected = selectedArgb == LASER_RED_ARGB,
            onSelect = onSelect,
            modifier = Modifier.weight(1f),
        )
        LaserColorSwatch(
            color = SlideTokens.LaserAmber,
            argb = LASER_AMBER_ARGB,
            label = copy.laserColorAmber,
            selected = selectedArgb == LASER_AMBER_ARGB,
            onSelect = onSelect,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LaserColorSwatch(
    color: Color,
    argb: Long,
    label: String,
    selected: Boolean,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .slideControlFocusReport()
            .heightIn(min = SlideTokens.HitMin)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = { onSelect(argb) },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space4),
    ) {
        Box(
            modifier = Modifier
                .size(SWATCH_SIZE_DP.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) SELECTED_RIM_DP.dp else 1.dp,
                    color = if (selected) SlideTokens.BrandInk else SlideTokens.HairlineStrong,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = SlideIcons.Check,
                    contentDescription = null,
                    tint = SlideTokens.InkOnBrand,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Text(
            text = label,
            fontSize = SlideTokens.MetaSize,
            fontWeight = if (selected) SlideTokens.WeightBold else SlideTokens.WeightMedium,
            color = if (selected) SlideTokens.BrandInk else SlideTokens.Ink2,
            maxLines = 1,
        )
    }
}

private fun textScaleLabel(copy: SlideCopy, scale: Float): String = when (scale) {
    SlideSettings.DEFAULT_TEXT_SCALE -> copy.textScaleStandard
    TEXT_SCALE_LARGE -> copy.textScaleLarge
    else -> copy.textScaleXlarge
}

private const val SPOT_MIN: Float = 0.08f
private const val SPOT_MAX: Float = 0.25f
private const val SPOT_STEP: Float = 0.01f
private val SPOT_RANGE: ClosedFloatingPointRange<Float> = SPOT_MIN..SPOT_MAX

private const val TIMER_MIN: Float = 30f
private const val TIMER_MAX: Float = 300f
private const val TIMER_STEP_FLOAT: Float = 5f
private val TIMER_RANGE: ClosedFloatingPointRange<Float> = TIMER_MIN..TIMER_MAX

private const val PERCENT_SCALE: Int = 100
private const val TEXT_SCALE_LARGE: Float = 1.15f

private const val LASER_CYAN_ARGB: Long = 0xFF12B5ACL
private const val LASER_RED_ARGB: Long = 0xFFD24B5EL
private const val LASER_AMBER_ARGB: Long = 0xFFB97E1FL

private const val SWATCH_SIZE_DP: Int = 52
private const val SELECTED_RIM_DP: Int = 3
private const val DANGER_WASH_ALPHA: Float = 0.10f
private const val DANGER_RIM_ALPHA: Float = 0.35f
