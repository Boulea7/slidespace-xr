package io.github.boulea7.slidespace.ui.audience

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import io.github.boulea7.slidespace.app.InputSource
import io.github.boulea7.slidespace.app.PointerTool
import io.github.boulea7.slidespace.app.SlideIntent
import io.github.boulea7.slidespace.app.SlideState
import io.github.boulea7.slidespace.domain.NormalizedPoint
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens

/**
 * W1 16:9 white canvas (WP7 / SPEC 4.3). [BoxWithConstraints] fits a strict
 * 16:9 paper rectangle inside the available area without cropping the page; the
 * white [SlideTokens.CanvasPaper] blends with white PDF pages.
 *
 * The paper is partitioned into three vertical regions:
 * - left / right flip hot zones, each [SlideTokens.FlipHotZoneFraction] (12%)
 *   of the canvas width and full height (≥60dp), with tap + semantics and a
 *   hover glass highlight / spatial hover effect;
 * - the central [SlideTokens.PointerOverlayFraction] (76%) slot reserved for
 *   the WP9 laser/spotlight canvas; its pointer moves are mapped through
 *   [PointerMath.pointerToNormalized] into the shared state point.
 *
 * Page bitmaps come from [PageImage] via the injected [PageImageProvider].
 */
@Composable
fun SlideCanvas(
    state: SlideState,
    copy: SlideCopy,
    imageProvider: PageImageProvider,
    onDispatch: (SlideIntent) -> Unit,
    modifier: Modifier = Modifier,
    /** True while the keyboard L laser-move hold is active (drives full brightness). */
    laserMoveHeld: () -> Boolean = { false },
    /** S10 blank veil painted over the paper; the overlay is pointer-transparent. */
    veilVisible: Boolean = false,
    /** Whether the first-use bright-veil risk row has been acknowledged. */
    veilRiskAcknowledged: Boolean = true,
    /** Persist the risk acknowledgement (wired to UpdateSettings by AudienceScreen). */
    onAcknowledgeRisk: () -> Unit = {},
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val aspect = CANVAS_ASPECT
        // Fit the 16:9 rectangle inside the constraints without cropping.
        val canvasWidth = if (maxWidth <= maxHeight * aspect) maxWidth else maxHeight * aspect
        val canvasHeight = canvasWidth / aspect
        val shape = RoundedCornerShape(SlideTokens.RadiusRow)
        val density = LocalDensity.current
        val canvasWidthPx = with(density) { canvasWidth.toPx() }
        val canvasHeightPx = with(density) { canvasHeight.toPx() }
        val sideInsetPx = canvasWidthPx * SlideTokens.FlipHotZoneFraction

        // Controller trigger / pinch press tracked from the pointer stream;
        // combined with the keyboard L hold it drives LaserCanvas active state.
        var pointerPressed by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .width(canvasWidth)
                .height(canvasHeight)
                .clip(shape)
                .background(SlideTokens.CanvasPaper)
                .border(width = 1.dp, color = SlideTokens.Hairline, shape = shape),
        ) {
            val load = state.pageStates[state.currentIndex] ?: PageLoadLoading
            PageImage(
                load = load,
                pageNumber0Based = state.currentIndex,
                pageCount = state.pageCount,
                copy = copy,
                provider = imageProvider,
            )

            // WP9 pointer-tool overlays consume the shared normalized point and
            // the settings colour/radius. They draw only (no pointer modifiers),
            // so the transparent move slot and flip hot zones stay interactive.
            when (state.pointerTool) {
                PointerTool.LASER -> LaserCanvas(
                    point = state.laserPoint,
                    colorArgb = state.settings.laserColorArgb,
                    active = pointerPressed || laserMoveHeld(),
                    reduceMotion = state.settings.reduceMotion,
                    modifier = Modifier.matchParentSize(),
                )

                PointerTool.SPOTLIGHT -> SpotlightCanvas(
                    center = state.laserPoint ?: NormalizedPoint.CENTER,
                    radiusFraction = state.settings.spotRadiusFraction,
                    modifier = Modifier.matchParentSize(),
                )

                PointerTool.NONE -> Unit
            }

            // Central 76% pointer-overlay slot (WP9 mounts Laser/Spotlight here).
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(canvasWidth * SlideTokens.PointerOverlayFraction)
                    .fillMaxHeight()
                    .pointerInput(canvasWidthPx, canvasHeightPx) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull() ?: continue
                                pointerPressed = change.pressed
                                // The slot is inset by one 12% hot zone on the left;
                                // map into full-canvas normalized coordinates via the
                                // platform ray/pointer adapter so the WP9 overlay
                                // aligns exactly with the page. Controller rays reach
                                // planar windows as these Compose pointer events.
                                val normalized = ControllerRayMapping.overlaySlotToCanvasNormalized(
                                    slotLocalXPx = change.position.x,
                                    slotLocalYPx = change.position.y,
                                    sideInsetPx = sideInsetPx,
                                    canvasWidthPx = canvasWidthPx,
                                    canvasHeightPx = canvasHeightPx,
                                ) ?: continue
                                onDispatch(
                                    SlideIntent.MovePointer(
                                        NormalizedPoint.clamped(normalized.x, normalized.y),
                                    ),
                                )
                            }
                        }
                    },
            )

            FlipHotZone(
                side = HotZoneSide.LEFT,
                canvasWidth = canvasWidth,
                pageIndex = state.currentIndex,
                pageCount = state.pageCount,
                copy = copy,
                onFlip = {
                    onDispatch(SlideIntent.Flip(delta = -1, source = InputSource.POINTER))
                },
                modifier = Modifier.align(Alignment.CenterStart),
            )
            FlipHotZone(
                side = HotZoneSide.RIGHT,
                canvasWidth = canvasWidth,
                pageIndex = state.currentIndex,
                pageCount = state.pageCount,
                copy = copy,
                onFlip = {
                    onDispatch(SlideIntent.Flip(delta = 1, source = InputSource.POINTER))
                },
                modifier = Modifier.align(Alignment.CenterEnd),
            )

            // S10 blank veil is the topmost paper child but paints only (no
            // pointer modifiers), so the side flip hot zones and the central
            // laser slot keep settling page turns while the veil is visible.
            if (veilVisible) {
                BlankVeilOverlay(
                    copy = copy,
                    riskAcknowledged = veilRiskAcknowledged,
                    onAcknowledgeRisk = onAcknowledgeRisk,
                )
            }
        }
    }
}

private enum class HotZoneSide { LEFT, RIGHT }

/** One transparent side flip hot zone with hover highlight and semantics. */
@Composable
private fun FlipHotZone(
    side: HotZoneSide,
    canvasWidth: androidx.compose.ui.unit.Dp,
    pageIndex: Int,
    pageCount: Int,
    copy: SlideCopy,
    onFlip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val a11yLabel = if (side == HotZoneSide.LEFT) copy.canvasPrevA11y else copy.canvasNextA11y
    val pageText = CopyFormat.format(copy.pageIndicator, "n" to pageIndex + 1, "N" to pageCount)
    val actionLabel = if (side == HotZoneSide.LEFT) "${copy.prevPage} $pageText" else "${copy.nextPage} $pageText"

    Box(
        modifier = modifier
            .width(canvasWidth * SlideTokens.FlipHotZoneFraction)
            .fillMaxHeight()
            .heightIn(min = SlideTokens.HitMin)
            .hoverable(interactionSource)
            .spatialHoverEffect()
            .then(
                if (hovered) {
                    Modifier.background(SlideTokens.BrandSoft)
                } else {
                    Modifier
                },
            )
            .pointerInput(side) {
                detectTapGestures(onTap = { onFlip() })
            }
            .semantics {
                contentDescription = a11yLabel
                onClick(label = actionLabel) {
                    onFlip()
                    true
                }
            },
    )
}

/** Default loading state used when the controller has not published a PageLoad. */
private val PageLoadLoading = io.github.boulea7.slidespace.app.PageLoad.Loading

/** 16:9 aspect ratio (width / height). */
private const val CANVAS_ASPECT: Float = 16f / 9f
