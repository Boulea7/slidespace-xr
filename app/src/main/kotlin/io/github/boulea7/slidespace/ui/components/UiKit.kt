package io.github.boulea7.slidespace.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface
import io.github.boulea7.slidespace.tokens.slideHitTarget
import io.github.boulea7.slidespace.ui.input.LocalSlideKeyContext

/** Visual tile size of [SlideIconButton]; the click target is at least [SlideTokens.HitMin]. */
private val IconButtonVisual: Dp = 64.dp

/**
 * Report focus of a kit control to the active window's [SlideKeyContext] so the
 * root key router hands Space/Enter to the focused control instead of flipping.
 * Outside a window key context (Roborazzi leaf trees) this is a no-op.
 */
@Composable
fun Modifier.slideControlFocusReport(): Modifier {
    val context = LocalSlideKeyContext.current ?: return this
    return this.onFocusChanged { state -> context.setControlFocused(state.isFocused) }
}

/**
 * Primary brand button: solid deep-teal [SlideTokens.BrandInk] fill with
 * white text, 16dp corner radius, 60dp minimum height; the pressed state uses
 * the stronger [SlideTokens.BrandInkStrong]. This is the only prominent action
 * style on every SlideSpace surface (hard visual rule: no near-black fills).
 */
@Composable
fun SlidePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    contentDescription: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val container by animateColorAsState(
        targetValue = when {
            !enabled -> SlideTokens.BrandInk.copy(alpha = 0.45f)
            pressed -> SlideTokens.BrandInkStrong
            else -> SlideTokens.BrandInk
        },
        label = "slidePrimaryContainer",
    )
    val shape = RoundedCornerShape(SlideTokens.RadiusControl)
    Box(
        modifier = modifier
            .slideControlFocusReport()
            .heightIn(min = SlideTokens.HitMin)
            .clip(shape)
            .background(container)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = SlideTokens.Space24, vertical = SlideTokens.Space12),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space8),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = SlideTokens.InkOnBrand,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = text,
                fontSize = SlideTokens.BodySize,
                fontWeight = SlideTokens.WeightSemibold,
                color = SlideTokens.InkOnBrand,
                maxLines = 1,
            )
        }
    }
}

/**
 * Secondary glass button: translucent white liquid-glass capsule with deep-teal
 * ink text; 60dp minimum height. Used for every non-primary action.
 */
@Composable
fun SlideGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    contentDescription: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(SlideTokens.RadiusControl)
    Box(
        modifier = modifier
            .slideControlFocusReport()
            .heightIn(min = SlideTokens.HitMin)
            .slideGlassSurface(
                shape = shape,
                fill = if (pressed) SlideTokens.GlassStrong else SlideTokens.GlassPill,
                elevation = SlideTokens.ShadowControlElevation,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = SlideTokens.Space20, vertical = SlideTokens.Space12),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space8),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) SlideTokens.BrandInkStrong else SlideTokens.Ink3,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = text,
                fontSize = SlideTokens.BodySmSize,
                fontWeight = SlideTokens.WeightMedium,
                color = if (enabled) SlideTokens.BrandInkStrong else SlideTokens.Ink3,
                maxLines = 1,
            )
        }
    }
}

/**
 * Icon-only button: a 64dp visual glass tile with a [SlideTokens.HitMin]
 * (60dp) minimum click target. [selected] renders the solid brand-ink state
 * with a white glyph (active laser/spotlight tool, current thumbnail rim is
 * handled separately).
 */
@Composable
fun SlideIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    tint: Color? = null,
    iconSize: Int = 26,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val glyphTint = tint ?: when {
        !enabled -> SlideTokens.Ink3
        selected -> SlideTokens.InkOnBrand
        else -> SlideTokens.BrandInkStrong
    }
    val tileFill = when {
        selected -> SlideTokens.BrandInk
        pressed -> SlideTokens.GlassStrong
        hovered -> SlideTokens.GlassStrong
        else -> SlideTokens.GlassStrong
    }
    Box(
        modifier = modifier
            .slideControlFocusReport()
            .slideHitTarget()
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(IconButtonVisual)
                .slideGlassSurface(
                    shape = RoundedCornerShape(SlideTokens.RadiusIcon),
                    fill = tileFill,
                    opaque = selected,
                    elevation = SlideTokens.ShadowChromeElevation,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = glyphTint,
                modifier = Modifier.size(iconSize.dp),
            )
        }
    }
}

/** White liquid-glass card container with consistent padding and radius. */
@Composable
fun SlideCard(
    modifier: Modifier = Modifier,
    padding: Dp = SlideTokens.Space16,
    shape: RoundedCornerShape = RoundedCornerShape(SlideTokens.RadiusPanel),
    fill: Color = SlideTokens.GlassCard,
    opaque: Boolean = false,
    elevation: Dp = SlideTokens.ShadowPanelElevation,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .slideGlassSurface(shape = shape, fill = fill, opaque = opaque, elevation = elevation)
            .padding(padding),
        content = content,
    )
}

/**
 * Selectable chip with a 60dp minimum height. Selected uses the solid brand
 * ink + white text; unselected is translucent white glass.
 */
@Composable
fun SlideChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    fontSize: TextUnit = SlideTokens.BodySmSize,
    maxLines: Int = 1,
    horizontalPadding: Dp = SlideTokens.Space20,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val container = when {
        !enabled -> SlideTokens.GlassPlate
        selected -> SlideTokens.BrandInk
        pressed -> SlideTokens.GlassStrong
        else -> SlideTokens.GlassPill
    }
    val ink = if (selected) SlideTokens.InkOnBrand else SlideTokens.BrandInkStrong
    val shape = RoundedCornerShape(SlideTokens.RadiusPill)
    Row(
        modifier = modifier
            .slideControlFocusReport()
            .heightIn(min = SlideTokens.HitMin)
            .clip(shape)
            .background(container)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding, vertical = SlideTokens.Space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space8),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (enabled) ink else SlideTokens.Ink3,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = text,
            fontSize = fontSize,
            fontWeight = if (selected) SlideTokens.WeightSemibold else SlideTokens.WeightMedium,
            color = if (enabled) ink else SlideTokens.Ink3,
            maxLines = maxLines,
        )
    }
}

/**
 * Generic equal-width segmented control; every segment is a 60dp-minimum
 * button. The selected segment is the solid brand-ink state. Keyboard Tab
 * moves between segments and Enter/Space activates the focused one.
 */
@Composable
fun <T> SlideSegmented(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    chipFontSize: TextUnit = SlideTokens.BodySmSize,
    chipMaxLines: Int = 1,
    chipHorizontalPadding: Dp = SlideTokens.Space20,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            SlideChip(
                text = label(option),
                selected = isSelected,
                enabled = enabled,
                onClick = { if (enabled) onSelect(option) },
                modifier = Modifier.weight(1f),
                fontSize = chipFontSize,
                maxLines = chipMaxLines,
                horizontalPadding = chipHorizontalPadding,
            )
        }
    }
}

/** Section title used inside settings / presenter cards. */
@Composable
fun SlideSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SlideTokens.Ink1,
) {
    Text(
        text = text,
        fontSize = SlideTokens.SectionSize,
        fontWeight = SlideTokens.WeightSemibold,
        color = color,
        maxLines = 1,
        modifier = modifier,
    )
}

/** Thin light hairline divider (low-alpha brand ink, never black). */
@Composable
fun SlideDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(SlideTokens.Hairline),
    )
}

/**
 * Brand slider row with a 60dp touch height, a custom drawn track/thumb and
 * arrow-key stepping. [value] is already in [range]; [step] (when > 0) snaps
 * drag/keyboard changes to the given increment.
 */
@Composable
fun SlideSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    valueText: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    step: Float = 0f,
    keyStep: Float = 1f,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SlideTokens.HitMin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        Text(
            text = label,
            fontSize = SlideTokens.BodySmSize,
            fontWeight = SlideTokens.WeightMedium,
            color = SlideTokens.Ink2,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        SlideSlider(
            value = value,
            range = range,
            enabled = enabled,
            step = step,
            keyStep = keyStep,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1.4f),
        )
        Text(
            text = valueText,
            fontSize = SlideTokens.BodySmSize,
            fontWeight = SlideTokens.WeightBold,
            color = SlideTokens.LaserCyanInk,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.semantics { contentDescription = valueText },
        )
    }
}

/**
 * Custom brand slider: 60dp-high touch target, rounded track with the brand
 * active portion and a white rimmed thumb. Supports drag, tap-to-set and
 * DPAD left/right keyboard stepping.
 */
@Composable
fun SlideSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    step: Float = 0f,
    keyStep: Float = 1f,
) {
    val context = LocalSlideKeyContext.current
    val fraction = if (range.endInclusive == range.start) {
        0f
    } else {
        ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    }
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = SlideTokens.HitMin)
            .slideControlFocusReport()
            .focusableIfEnabled(enabled)
            .onFocusChanged { state -> context?.setControlFocused(state.isFocused) }
            .onSliderKeyEvent(enabled, range, step, keyStep, value, onValueChange)
            .pointerSliderGestures(enabled, range, step, onValueChange)
            .semantics { contentDescription = value.toString() },
        contentAlignment = Alignment.CenterStart,
    ) {
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(SlideTokens.HitMin),
        ) {
            val trackY = size.height / 2f
            val trackHeight = 6.dp.toPx()
            val trackRadius = trackHeight / 2f
            val trackLeft = 10.dp.toPx()
            val trackRight = size.width - 10.dp.toPx()
            val trackWidth = trackRight - trackLeft
            // Track.
            drawRoundRect(
                color = SlideTokens.Track,
                topLeft = androidx.compose.ui.geometry.Offset(trackLeft, trackY - trackHeight / 2f),
                size = androidx.compose.ui.geometry.Size(trackWidth, trackHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackRadius, trackRadius),
            )
            // Active portion.
            val activeWidth = trackWidth * fraction
            if (activeWidth > 0f) {
                drawRoundRect(
                    color = if (enabled) SlideTokens.BrandInk else SlideTokens.Ink3.copy(alpha = 0.5f),
                    topLeft = androidx.compose.ui.geometry.Offset(trackLeft, trackY - trackHeight / 2f),
                    size = androidx.compose.ui.geometry.Size(activeWidth, trackHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackRadius, trackRadius),
                )
            }
            // Thumb.
            val thumbX = trackLeft + activeWidth
            val thumbRadius = 13.dp.toPx()
            drawCircle(color = SlideTokens.ShadowTintSoft, radius = thumbRadius + 2.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(thumbX, trackY + 1.dp.toPx()))
            drawCircle(color = SlideTokens.Paper2, radius = thumbRadius,
                center = androidx.compose.ui.geometry.Offset(thumbX, trackY))
            drawCircle(color = SlideTokens.BrandInk, radius = 5.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(thumbX, trackY))
        }
    }
}

/** Brand switch row: label + custom glass switch with a 60dp row height. */
@Composable
fun SlideSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    a11yDescription: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SlideTokens.HitMin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        Text(
            text = label,
            fontSize = SlideTokens.BodySize,
            fontWeight = SlideTokens.WeightMedium,
            color = SlideTokens.Ink1,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        SlideSwitch(
            checked = checked,
            enabled = enabled,
            onChange = onCheckedChange,
            contentDescription = a11yDescription ?: label,
        )
    }
}

/** Custom brand switch (teal when on, light track when off), 60dp target. */
@Composable
fun SlideSwitch(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> SlideTokens.Track
            checked -> SlideTokens.BrandInk
            else -> SlideTokens.Track
        },
        label = "slideSwitchTrack",
    )
    val thumbX by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (checked) 26.dp else 4.dp,
        label = "slideSwitchThumbX",
    )
    Box(
        modifier = modifier
            .slideControlFocusReport()
            .slideHitTarget()
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
                onClick = { onChange(!checked) },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .size(width = 52.dp, height = 30.dp)
                .clip(RoundedCornerShape(SlideTokens.RadiusPill))
                .background(trackColor),
        ) {
            Box(
                modifier = Modifier
                    .padding(start = thumbX)
                    .padding(vertical = 3.dp)
                    .size(24.dp)
                    .clip(RoundedCornerShape(SlideTokens.RadiusPill))
                    .background(SlideTokens.Paper2),
            )
        }
    }
}
