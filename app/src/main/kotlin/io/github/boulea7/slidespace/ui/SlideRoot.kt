package io.github.boulea7.slidespace.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.windows.Subwindow
import com.pico.spatial.ui.design.windows.SubwindowPlacement
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.Form
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.WindowContainer
import com.pico.spatial.ui.foundation.dsl.WindowContainerSize
import com.pico.spatial.ui.foundation.dsl.WorldScale
import com.pico.spatial.ui.platform.LocalControllerHapticConfiguration
import com.pico.spatial.ui.platform.ViewPoint
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.resize.ContainerResizeType
import io.github.boulea7.slidespace.app.Phase
import io.github.boulea7.slidespace.app.SlideIntent
import io.github.boulea7.slidespace.app.SlideState
import io.github.boulea7.slidespace.app.ports.NoopHapticPort
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.platform.LocalSlidePdfPicker
import io.github.boulea7.slidespace.platform.SlideAppSingleton
import io.github.boulea7.slidespace.platform.SlidePdfPicker
import io.github.boulea7.slidespace.spatial.SlideHapticBridge
import io.github.boulea7.slidespace.spatial.ZeroHoverBuzzHapticConfiguration
import io.github.boulea7.slidespace.spatial.rememberSlideHapticPort
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface
import io.github.boulea7.slidespace.tokens.slideHitTarget
import io.github.boulea7.slidespace.ui.audience.AudienceScreenContent
import io.github.boulea7.slidespace.ui.audience.EmptyPageImageProvider
import io.github.boulea7.slidespace.ui.presenter.PresenterScreenContent
import io.github.boulea7.slidespace.ui.settings.SettingsSubwindowPanel
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Frozen surface ids (SPEC section 3.1 / 4.1). The Manifest container id for
 * W1 stays `MainPlanarWindow` (the PICO window-container meta-data key); the
 * controller and soak reports use the logical surface id [AUDIENCE_SURFACE_ID].
 */
const val AUDIENCE_SURFACE_ID = "audience"

/** W2 Presenter window container id (opened at runtime via the spatial navigator). */
const val PRESENTER_WINDOW_ID = "presenter"

/** Settings Subwindow follows the front and left viewpoints (right-hand side). */
private val SETTINGS_FOLLOW_POINTS: Set<ViewPoint> = setOf(ViewPoint.Front, ViewPoint.Left)

/**
 * Font-scale wrapper for the three accessibility text scales (1.0 / 1.15 / 1.3
 * from settings, wired in a later package). WP1 always passes 1f.
 */
@Composable
fun SlideTextDensity(fontScale: Float, content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalDensity provides Density(
            density = LocalDensity.current.density,
            fontScale = fontScale,
        ),
    ) {
        content()
    }
}

/** Resolve the SAF picker from the Composition context (the SlideActivity). */
private fun resolveSlidePicker(context: Context): SlidePdfPicker? =
    generateSequence(context) { current -> (current as? ContextWrapper)?.baseContext }
        .firstOrNull { it is SlidePdfPicker } as? SlidePdfPicker

/** Walk a ContextWrapper chain to the hosting Activity (for unhandled Esc finish). */
private fun Context.findActivity(): Activity? =
    generateSequence(this) { current -> (current as? ContextWrapper)?.baseContext }
        .firstOrNull { it is Activity } as? Activity

/**
 * Static 60dp glass chip used by the WP1 shell placeholders. It is a visual
 * chip (no click handler yet); real controls with action wiring arrive with
 * the screen packages. Primary chips use the solid deep-teal brand ink with
 * white text (hard visual rule); secondary chips use translucent white glass.
 */
@Composable
private fun ShellChip(
    label: String,
    primary: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .slideHitTarget()
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusControl),
                fill = if (primary) SlideTokens.BrandInk else SlideTokens.GlassPill,
                opaque = primary,
                elevation = SlideTokens.ShadowControlElevation,
            )
            .padding(horizontal = SlideTokens.Space24, vertical = SlideTokens.Space12),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = SlideTokens.BodySmSize,
            fontWeight = SlideTokens.WeightMedium,
            color = if (primary) SlideTokens.InkOnBrand else SlideTokens.BrandInkStrong,
        )
    }
}

/** Small original brand tile: white glass square with a cyan laser dot. */
@Composable
private fun BrandTile(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(SlideTokens.HitMin)
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusIcon),
                fill = SlideTokens.GlassStrong,
                elevation = SlideTokens.ShadowChromeElevation,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(SlideTokens.LaserCyan, CircleShape),
        )
        Box(
            modifier = Modifier
                .padding(6.dp)
                .size(7.dp)
                .background(SlideTokens.Paper2, CircleShape)
                .align(Alignment.TopStart),
        )
    }
}

/**
 * W1 Audience inner tree (WP1 shell placeholder). Pure Compose only: no Spatial
 * container, so it is the exact tree Roborazzi renders. Later packages replace
 * the hero card with the 16:9 page canvas, flip hot zones and tool canvases.
 */
@Composable
fun AudienceShellPlaceholder(copy: SlideCopy = ZhCopy) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(SlideTokens.Paper1, SlideTokens.Paper0),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(SlideTokens.Space32),
            verticalArrangement = Arrangement.spacedBy(SlideTokens.Space24),
        ) {
            // Top brand / navigation row.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
            ) {
                BrandTile()
                Text(
                    text = copy.brandTitle,
                    fontSize = SlideTokens.TitleSize,
                    fontWeight = SlideTokens.WeightSemibold,
                    color = SlideTokens.Ink1,
                )
                Spacer(modifier = Modifier.weight(1f))
                ShellChip(copy.navPresenter)
                ShellChip(copy.navSettings)
            }

            // Center hero glass card.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .slideGlassSurface(
                            shape = RoundedCornerShape(SlideTokens.RadiusWindow),
                            fill = SlideTokens.GlassWindow,
                            elevation = SlideTokens.ShadowPanelElevation,
                        )
                        .padding(horizontal = SlideTokens.Space48, vertical = SlideTokens.Space40),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(SlideTokens.Space20),
                ) {
                    Text(
                        text = copy.appName,
                        fontSize = SlideTokens.HeroSize,
                        fontWeight = SlideTokens.WeightBold,
                        color = SlideTokens.BrandInk,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = copy.shellAudienceHint,
                        fontSize = SlideTokens.BodySize,
                        fontWeight = SlideTokens.WeightMedium,
                        color = SlideTokens.Ink2,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 760.dp),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ShellChip(copy.statusReady, primary = true)
                        ShellChip(copy.loading)
                        ShellChip(copy.retry)
                    }
                }
            }

            // Bottom static control strip (visual chips; real flip controls in WP7).
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.slideGlassSurface(
                        shape = RoundedCornerShape(SlideTokens.RadiusPill),
                        fill = SlideTokens.GlassPill,
                        elevation = SlideTokens.ShadowChromeElevation,
                    ).padding(horizontal = SlideTokens.Space24, vertical = SlideTokens.Space12),
                    horizontalArrangement = Arrangement.spacedBy(SlideTokens.DestructiveGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ShellChip(copy.navPresenter, primary = true)
                    ShellChip(copy.navSettings)
                    Text(
                        text = "00:00",
                        fontSize = SlideTokens.CardTitleSize,
                        fontWeight = SlideTokens.WeightSemibold,
                        color = SlideTokens.BrandInkStrong,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }
}

/**
 * W2 Presenter inner tree (WP1 shell placeholder). Pure Compose only; later
 * packages fill the current page pane, next-page thumb, notes editor, timer
 * card and thumbnail strip from the single SlideController state.
 */
@Composable
fun PresenterShellPlaceholder(copy: SlideCopy = ZhCopy) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(SlideTokens.Paper1, SlideTokens.Paper0),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(SlideTokens.Space24),
            verticalArrangement = Arrangement.spacedBy(SlideTokens.Space16),
        ) {
            // Presenter top bar.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
            ) {
                BrandTile(modifier = Modifier.size(48.dp))
                Text(
                    text = copy.navPresenter,
                    fontSize = SlideTokens.SectionSize,
                    fontWeight = SlideTokens.WeightSemibold,
                    color = SlideTokens.Ink1,
                )
                Spacer(modifier = Modifier.weight(1f))
                ShellChip(copy.close)
            }

            // Main two-column body.
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
            ) {
                // Left ~62%: current page canvas placeholder.
                Column(
                    modifier = Modifier
                        .weight(1.62f)
                        .slideGlassSurface(
                            shape = RoundedCornerShape(SlideTokens.RadiusPanel),
                            fill = SlideTokens.GlassWindow,
                        )
                        .padding(SlideTokens.Space20),
                    verticalArrangement = Arrangement.spacedBy(SlideTokens.Space16),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(SlideTokens.CanvasPaper, RoundedCornerShape(SlideTokens.RadiusRow))
                            .border(
                                width = 1.dp,
                                color = SlideTokens.Hairline,
                                shape = RoundedCornerShape(SlideTokens.RadiusRow),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(SlideTokens.LaserCyan, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .background(SlideTokens.Paper2, CircleShape),
                                )
                            }
                            Text(
                                text = copy.appName,
                                fontSize = SlideTokens.CardTitleSize,
                                fontWeight = SlideTokens.WeightSemibold,
                                color = SlideTokens.BrandInk,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    Text(
                        text = copy.shellPresenterHint,
                        fontSize = SlideTokens.BodySmSize,
                        fontWeight = SlideTokens.WeightMedium,
                        color = SlideTokens.Ink2,
                    )
                }

                // Right rail: timer + notes placeholder.
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .slideGlassSurface(
                            shape = RoundedCornerShape(SlideTokens.RadiusPanel),
                            fill = SlideTokens.GlassWindow,
                        )
                        .padding(SlideTokens.Space20),
                    verticalArrangement = Arrangement.spacedBy(SlideTokens.Space16),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .slideGlassSurface(
                                shape = RoundedCornerShape(SlideTokens.RadiusRow),
                                fill = SlideTokens.GlassPlate,
                                elevation = SlideTokens.ShadowControlElevation,
                            )
                            .padding(SlideTokens.Space16),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(SlideTokens.Space4)) {
                            Text(
                                text = "00:00",
                                fontSize = SlideTokens.HeroSize,
                                fontWeight = SlideTokens.WeightBold,
                                color = SlideTokens.BrandInk,
                                fontFamily = FontFamily.Monospace,
                            )
                            Text(
                                text = copy.statusReady,
                                fontSize = SlideTokens.MetaSize,
                                fontWeight = SlideTokens.WeightMedium,
                                color = SlideTokens.LaserCyanInk,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(SlideTokens.GlassInput, RoundedCornerShape(SlideTokens.RadiusRow))
                            .border(
                                width = 1.dp,
                                color = SlideTokens.Hairline,
                                shape = RoundedCornerShape(SlideTokens.RadiusRow),
                            )
                            .padding(SlideTokens.Space16),
                    ) {
                        Text(
                            text = copy.shellPresenterHint,
                            fontSize = SlideTokens.BodySmSize,
                            fontWeight = SlideTokens.WeightMedium,
                            color = SlideTokens.Ink3,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
                    ) {
                        ShellChip(copy.confirm, primary = true, modifier = Modifier.weight(1f))
                        ShellChip(copy.cancel, modifier = Modifier.weight(1f))
                    }
                }
            }

            // Bottom thumbnail strip (static placeholders; current tile rimmed).
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(6) { index ->
                    val current = index == 0
                    Box(
                        modifier = Modifier
                            .height(68.dp)
                            .weight(1f)
                            .slideGlassSurface(
                                shape = RoundedCornerShape(SlideTokens.RadiusTile),
                                fill = if (current) SlideTokens.GlassStrong else SlideTokens.GlassCard,
                                elevation = SlideTokens.ShadowControlElevation,
                            )
                            .then(
                                if (current) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = SlideTokens.BrandInk,
                                        shape = RoundedCornerShape(SlideTokens.RadiusTile),
                                    )
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${index + 1}",
                            fontSize = SlideTokens.BodySmSize,
                            fontWeight = if (current) SlideTokens.WeightBold else SlideTokens.WeightMedium,
                            color = if (current) SlideTokens.BrandInk else SlideTokens.Ink2,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }
    }
}

/**
 * SlideSpace Spatial window graph (built by [io.github.boulea7.slidespace.SlideApplication]
 * via `launch(::slideSpaceApp)`):
 *
 * 1. [DefaultWindowContainer] - W1 Audience (Manifest MainPlanarWindow,
 *    1280x720dp Planar, system material background);
 * 2. [WindowContainer] id [PRESENTER_WINDOW_ID] - W2 Presenter
 *    (1000x760dp, Automatic resize, Planar, Dynamic world scale, material
 *    background).
 *
 * Both inner trees are wrapped in [PicoTheme], the zero-hover-buzz haptic
 * configuration and the WP1 text-density scale. The Settings Subwindow (380dp)
 * is added by the settings package (S14).
 */
fun slideSpaceApp(scope: SpatialAppScope) = with(scope) {
    val appContainer = SlideAppSingleton.container
    val controller = appContainer?.controller

    DefaultWindowContainer {
        PicoTheme {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalControllerHapticConfiguration provides ZeroHoverBuzzHapticConfiguration,
            ) {
                val stateFlow = controller?.state ?: remember { MutableStateFlow(SlideState()) }
                val state by stateFlow.collectAsState()
                val copyFlow = appContainer?.i18n?.copyFlow
                    ?: remember { MutableStateFlow<SlideCopy>(ZhCopy) }
                val copy by copyFlow.collectAsState()
                // The controller is the source of truth for language; sync the
                // bilingual holder so every collected copy swaps instantly.
                LaunchedEffect(state.language) {
                    appContainer?.i18n?.setLanguage(state.language)
                }
                SlideTextDensity(state.settings.textScale) {
                    // WP9: bind the composition-bound PICO controller haptic port
                    // to the process bridge that the container's gated HapticPort
                    // delegates to. W1 is the always-alive main window; controller
                    // haptics are global, so W2/TimerCard cues reach this same port.
                    val slideHapticPort = rememberSlideHapticPort()
                    DisposableEffect(slideHapticPort) {
                        SlideHapticBridge.attach(slideHapticPort)
                        onDispose { SlideHapticBridge.detach(slideHapticPort) }
                    }
                    val navigator = LocalSpatialNavigator.current
                    val context = LocalContext.current
                    val picker = LocalSlidePdfPicker.current ?: resolveSlidePicker(context)
                    val imageProvider = appContainer?.imageProvider ?: EmptyPageImageProvider
                    val storageFlow = appContainer?.storageError
                        ?: remember { MutableStateFlow(false) }
                    val storageError by storageFlow.collectAsState()

                    // Close the declared W2 navigator container whenever the
                    // controller flag transitions to closed (W2 close button,
                    // P/Esc back chain or the W1 top-bar toggle).
                    LaunchedEffect(state.presenterOpen) {
                        if (!state.presenterOpen) {
                            WindowLauncher.closePresenterWindow(navigator)
                        }
                    }
                    // Import-completed haptic edge (gated by the settings switch).
                    var previousPhase by remember { mutableStateOf(state.phase) }
                    LaunchedEffect(state.phase) {
                        if (previousPhase == Phase.IMPORTING &&
                            state.phase == Phase.DECK &&
                            state.settings.hapticsEnabled
                        ) {
                            appContainer?.hapticPort?.importDone()
                        }
                        previousPhase = state.phase
                    }

                    val togglePresenter: () -> Unit = {
                        if (state.presenterOpen) {
                            WindowLauncher.closePresenterWindow(navigator)
                            controller?.dispatch(SlideIntent.SetPresenterOpen(false))
                        } else {
                            WindowLauncher.openPresenterWindow(navigator)
                            controller?.dispatch(SlideIntent.SetPresenterOpen(true))
                        }
                    }
                    val handleBack: () -> Unit = {
                        val handled = controller?.handleBack() ?: false
                        if (!handled) context.findActivity()?.finish()
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        AudienceScreenContent(
                            state = state,
                            copy = copy,
                            onDispatch = { intent -> controller?.dispatch(intent) },
                            picker = picker,
                            imageProvider = imageProvider,
                            haptics = appContainer?.hapticPort ?: NoopHapticPort,
                            onTogglePresenter = togglePresenter,
                            onOpenSettings = {
                                controller?.dispatch(SlideIntent.SetSettingsOpen(true))
                            },
                            onBack = handleBack,
                            storageError = storageError,
                            onRetryStorage = { appContainer?.retryStorage() },
                        )

                        // 380dp Settings Subwindow (Right, focusable; follows
                        // Front + Left viewpoints). The panel owns the legal
                        // reader and the clear-all confirm card.
                        if (state.settingsOpen) {
                            Subwindow(
                                followViewpoints = SETTINGS_FOLLOW_POINTS,
                                placement = SubwindowPlacement.Right,
                                focusable = true,
                            ) {
                                SettingsSubwindowPanel(
                                    state = state,
                                    copy = copy,
                                    onDispatch = { intent -> controller?.dispatch(intent) },
                                    onClose = {
                                        controller?.dispatch(SlideIntent.SetSettingsOpen(false))
                                    },
                                    onOpenRepository = { WindowLauncher.openRepository(context) },
                                    onBack = { controller?.handleBack() },
                                    onTogglePresenter = togglePresenter,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    WindowContainer(
        id = PRESENTER_WINDOW_ID,
        resizeType = ContainerResizeType.Automatic,
        defaultSize = WindowContainerSize(width = 1000.dp, height = 760.dp, depth = 0.dp),
        form = Form.Planar,
        worldScale = WorldScale.Dynamic,
        enableMaterialBackground = true,
    ) {
        PicoTheme {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalControllerHapticConfiguration provides ZeroHoverBuzzHapticConfiguration,
            ) {
                // W2 collects the SAME controller state/copy as W1; closing the
                // window never stops the controller, timer, renderer or cache.
                val presenterStateFlow = controller?.state
                    ?: remember { MutableStateFlow(SlideState()) }
                val presenterState by presenterStateFlow.collectAsState()
                val presenterCopyFlow = appContainer?.i18n?.copyFlow
                    ?: remember { MutableStateFlow<SlideCopy>(ZhCopy) }
                val presenterCopy by presenterCopyFlow.collectAsState()
                LaunchedEffect(presenterState.language) {
                    appContainer?.i18n?.setLanguage(presenterState.language)
                }
                SlideTextDensity(presenterState.settings.textScale) {
                    val presenterNavigator = LocalSpatialNavigator.current
                    val presenterImageProvider = appContainer?.imageProvider
                        ?: EmptyPageImageProvider
                    PresenterScreenContent(
                        state = presenterState,
                        copy = presenterCopy,
                        onDispatch = { intent -> controller?.dispatch(intent) },
                        imageProvider = presenterImageProvider,
                        haptics = appContainer?.hapticPort ?: NoopHapticPort,
                        onClosePresenter = {
                            // The W1 observer closes the declared navigator
                            // container when presenterOpen transitions false.
                            controller?.dispatch(SlideIntent.SetPresenterOpen(false))
                        },
                        onBack = {
                            val handled = controller?.handleBack() ?: false
                            if (!handled) {
                                WindowLauncher.closePresenterWindow(presenterNavigator)
                            }
                        },
                    )
                }
            }
        }
    }
}
