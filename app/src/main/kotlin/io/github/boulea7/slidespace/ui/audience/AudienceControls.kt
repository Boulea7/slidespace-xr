package io.github.boulea7.slidespace.ui.audience

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.app.InputSource
import io.github.boulea7.slidespace.app.PointerTool
import io.github.boulea7.slidespace.app.SlideIntent
import io.github.boulea7.slidespace.app.SlideState
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface
import io.github.boulea7.slidespace.ui.components.SlideIconButton
import io.github.boulea7.slidespace.ui.components.SlideIcons
import io.github.boulea7.slidespace.ui.components.SlideTimeFormat

/**
 * W1 bottom glass control capsule (WP7). Every control is a ≥60dp target with
 * ≥16dp gaps; the row is centered and stays within the 1280x720 panel. It
 * carries first/previous/page indicator/next/last, the exclusive laser /
 * spotlight tools, the S10 blank-veil toggle (B key equivalent; the selected
 * state uses the solid brand-ink tile with a white glyph) and the shared
 * per-page timer. The P1 bookmark and subtitle entries are still absent.
 */
@Composable
fun AudienceControls(
    state: SlideState,
    copy: SlideCopy,
    onDispatch: (SlideIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = state.pageCount
    val index = state.currentIndex
    val overtime = state.timer.overtimeSec > 0L ||
        state.timer.accumulatedMs / MILLIS_PER_SECOND > state.settings.timerTargetSeconds.toLong()
    val timerColor = if (overtime) SlideTokens.OvertimeRed else SlideTokens.BrandInkStrong

    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .slideGlassSurface(
                    shape = RoundedCornerShape(SlideTokens.RadiusPill),
                    fill = SlideTokens.GlassPill,
                    elevation = SlideTokens.ShadowChromeElevation,
                )
                .padding(horizontal = SlideTokens.Space20, vertical = SlideTokens.Space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
        ) {
            SlideIconButton(
                icon = SlideIcons.First,
                contentDescription = copy.firstPage,
                onClick = { onDispatch(SlideIntent.JumpTo(index = 0)) },
            )
            SlideIconButton(
                icon = SlideIcons.Prev,
                contentDescription = copy.prevPage,
                onClick = { onDispatch(SlideIntent.Flip(delta = -1, source = InputSource.POINTER)) },
            )

            Text(
                text = CopyFormat.format(
                    copy.pageIndicator,
                    "n" to index + 1,
                    "N" to count,
                ),
                fontSize = SlideTokens.CardTitleSize,
                fontWeight = SlideTokens.WeightSemibold,
                color = SlideTokens.BrandInkStrong,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.widthIn(min = PAGE_INDICATOR_MIN_WIDTH_DP.dp),
            )

            SlideIconButton(
                icon = SlideIcons.Next,
                contentDescription = copy.nextPage,
                onClick = { onDispatch(SlideIntent.Flip(delta = 1, source = InputSource.POINTER)) },
            )
            SlideIconButton(
                icon = SlideIcons.Last,
                contentDescription = copy.lastPage,
                onClick = { onDispatch(SlideIntent.JumpTo(index = count - 1)) },
            )

            VerticalDivider()

            SlideIconButton(
                icon = SlideIcons.Laser,
                contentDescription = copy.laserTool,
                selected = state.pointerTool == PointerTool.LASER,
                onClick = {
                    onDispatch(
                        SlideIntent.SetPointerTool(
                            if (state.pointerTool == PointerTool.LASER) PointerTool.NONE else PointerTool.LASER,
                        ),
                    )
                },
            )
            SlideIconButton(
                icon = SlideIcons.Spotlight,
                contentDescription = copy.spotlightTool,
                selected = state.pointerTool == PointerTool.SPOTLIGHT,
                onClick = {
                    onDispatch(
                        SlideIntent.SetPointerTool(
                            if (state.pointerTool == PointerTool.SPOTLIGHT) PointerTool.NONE else PointerTool.SPOTLIGHT,
                        ),
                    )
                },
            )

            SlideIconButton(
                icon = SlideIcons.BlankVeil,
                contentDescription = copy.blankVeilToggle,
                selected = state.blankVeil,
                onClick = { onDispatch(SlideIntent.ToggleBlankVeil) },
            )

            VerticalDivider()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space8),
                modifier = Modifier.padding(horizontal = SlideTokens.Space8),
            ) {
                Icon(
                    imageVector = SlideIcons.Timer,
                    contentDescription = null,
                    tint = timerColor,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = SlideTimeFormat.formatMmSs(state.timer.accumulatedMs),
                    fontSize = SlideTokens.CardTitleSize,
                    fontWeight = SlideTokens.WeightBold,
                    color = timerColor,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun VerticalDivider() {
    Box(
        modifier = Modifier
            .height(32.dp)
            .width(1.dp)
            .background(SlideTokens.HairlineStrong),
    )
}

private const val MILLIS_PER_SECOND: Long = 1_000L
private const val PAGE_INDICATOR_MIN_WIDTH_DP: Int = 104
