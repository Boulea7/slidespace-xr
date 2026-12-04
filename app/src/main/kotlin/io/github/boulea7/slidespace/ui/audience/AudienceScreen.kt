package io.github.boulea7.slidespace.ui.audience

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.app.ConfirmRequest
import io.github.boulea7.slidespace.app.PointerTool
import io.github.boulea7.slidespace.app.SlideIntent
import io.github.boulea7.slidespace.app.SlideState
import io.github.boulea7.slidespace.app.ports.HapticPort
import io.github.boulea7.slidespace.app.ports.NoopHapticPort
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.platform.SlidePdfPicker
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.components.ConfirmCard
import io.github.boulea7.slidespace.ui.components.StatusBannerView
import io.github.boulea7.slidespace.ui.components.SlideIconButton
import io.github.boulea7.slidespace.ui.components.SlideIcons
import io.github.boulea7.slidespace.ui.home.HomeScreenContent
import io.github.boulea7.slidespace.ui.input.LocalSlideKeyContext
import io.github.boulea7.slidespace.ui.input.SlideKeyContext
import io.github.boulea7.slidespace.ui.input.slideKeyPreview

/**
 * W1 Audience inner tree (WP7). Pure Compose only: no Spatial container API is
 * referenced here, so Roborazzi injects a fixture [SlideState], [SlideCopy] and
 * [PageImageProvider] and renders the exact tree. [io.github.boulea7.slidespace.ui.SlideRoot]'s
 * `DefaultWindowContainer` collects the production controller state and calls
 * this after the Spatial wrapping, replacing the WP1 placeholder.
 *
 * The root owns the physical-keyboard preview route ([SlideKeyRouter] adapter);
 * every keyboard action has an equivalent pointer/controller control.
 */
@Composable
fun AudienceScreenContent(
    state: SlideState,
    copy: SlideCopy,
    onDispatch: (SlideIntent) -> Unit,
    picker: SlidePdfPicker?,
    imageProvider: PageImageProvider,
    onTogglePresenter: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onBack: () -> Unit = {},
    storageError: Boolean = false,
    onRetryStorage: () -> Unit = {},
    keyContext: SlideKeyContext = remember { SlideKeyContext() },
    haptics: HapticPort = NoopHapticPort,
    modifier: Modifier = Modifier,
) {
    // Publish this window's key context so kit controls/sliders report focus
    // and the root router can yield Space/Enter/arrows to the focused control.
    CompositionLocalProvider(LocalSlideKeyContext provides keyContext) {
    // Edge haptic cues at the wiring layer (WP9): the pure children only
    // dispatch intents; the container supplies the settings-gated Spatial port.
    val hapticsEnabled = state.settings.hapticsEnabled
    val dispatchWithHaptics: (SlideIntent) -> Unit = { intent ->
        if (hapticsEnabled) {
            when (intent) {
                is SlideIntent.Flip,
                is SlideIntent.JumpTo,
                is SlideIntent.ResumeAt,
                -> haptics.flip()
                is SlideIntent.SetPointerTool ->
                    if (intent.tool == PointerTool.LASER) haptics.laserLock()
                else -> Unit
            }
        }
        onDispatch(intent)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(SlideTokens.Paper1, SlideTokens.Paper0),
                ),
            )
            .slideKeyPreview(
                keyContext = keyContext,
                currentPoint = { state.laserPoint },
                currentTool = { state.pointerTool },
                pageCount = { state.pageCount },
                dispatch = dispatchWithHaptics,
                onTogglePresenter = onTogglePresenter,
                onOpenSettings = onOpenSettings,
                onBack = onBack,
                // S13 GoHome keeps the deck session in state while showing the
                // HOME shelf; flip keys must only drive the deck in DECK phase.
                deckActive = {
                    state.phase == io.github.boulea7.slidespace.app.Phase.DECK
                },
            ),
    ) {
        if (storageError) {
            StorageErrorScreen(copy = copy, onRetry = onRetryStorage, modifier = Modifier.fillMaxSize())
            return@Box
        }

        when (state.phase) {
            // HOME and IMPORTING share the home surface; ImportBar reads progress.
            io.github.boulea7.slidespace.app.Phase.HOME,
            io.github.boulea7.slidespace.app.Phase.IMPORTING,
            -> HomeScreenContent(
                state = state,
                copy = copy,
                onDispatch = dispatchWithHaptics,
                picker = picker,
                onOpenPresenter = onTogglePresenter,
                onOpenSettings = onOpenSettings,
                modifier = Modifier.fillMaxSize(),
            )

            io.github.boulea7.slidespace.app.Phase.DECK -> DeckView(
                state = state,
                copy = copy,
                imageProvider = imageProvider,
                onDispatch = dispatchWithHaptics,
                onTogglePresenter = onTogglePresenter,
                onOpenSettings = onOpenSettings,
                laserMoveHeld = { keyContext.laserMoveHeld },
            )
        }

        // S13 global confirm host for every phase (HOME shelf DeleteDeck and
        // the legacy ClearAllData request). The scrim is a cool 10% BrandInk
        // wash (never a near-black fill); Esc/back reaches handleBack first
        // and cancels the request via the production onBack chain.
        state.confirm?.let { request ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SlideTokens.BrandInk.copy(alpha = DELETE_CONFIRM_SCRIM_ALPHA)),
                contentAlignment = Alignment.Center,
            ) {
                ConfirmCard(
                    confirm = request,
                    copy = copy,
                    onConfirm = { onDispatch(SlideIntent.Confirm) },
                    onCancel = { onDispatch(SlideIntent.CancelConfirm) },
                    deckName = (request as? ConfirmRequest.DeleteDeck)?.hash?.let { hash ->
                        state.decks.firstOrNull { it.id == hash }?.sourceName
                    },
                    modifier = Modifier.fillMaxWidth(DELETE_CONFIRM_CARD_WIDTH_FRACTION),
                )
            }
        }
    }
    }
}

/** DECK phase: compact top chrome, 16:9 canvas with overlays, bottom capsule. */
@Composable
private fun DeckView(
    state: SlideState,
    copy: SlideCopy,
    imageProvider: PageImageProvider,
    onDispatch: (SlideIntent) -> Unit,
    onTogglePresenter: () -> Unit,
    onOpenSettings: () -> Unit,
    laserMoveHeld: () -> Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = SlideTokens.Space24, vertical = SlideTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        DeckTopChrome(
            state = state,
            copy = copy,
            onDispatch = onDispatch,
            onTogglePresenter = onTogglePresenter,
            onOpenSettings = onOpenSettings,
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            SlideCanvas(
                state = state,
                copy = copy,
                imageProvider = imageProvider,
                onDispatch = onDispatch,
                modifier = Modifier.fillMaxSize(),
                laserMoveHeld = laserMoveHeld,
                veilVisible = state.blankVeil,
                veilRiskAcknowledged = state.settings.veilRiskAcknowledged,
                onAcknowledgeRisk = {
                    onDispatch(
                        SlideIntent.UpdateSettings(
                            state.settings.copy(veilRiskAcknowledged = true),
                        ),
                    )
                },
            )

            StatusBannerView(
                banner = state.banner,
                copy = copy,
                onDismiss = { onDispatch(SlideIntent.DismissBanner) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.92f)
                    .padding(top = SlideTokens.Space8),
            )

            state.resumePromptPage?.let { resumePage ->
                ResumeCard(
                    resumePromptPage0Based = resumePage,
                    copy = copy,
                    onResume = { page -> onDispatch(SlideIntent.ResumeAt(page)) },
                    onStartFromFirst = { onDispatch(SlideIntent.StartFromFirst) },
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }

        AudienceControls(state = state, copy = copy, onDispatch = onDispatch)
    }
}

/** Slim deck top-right chrome: language / presenter / settings (pointer fallback). */
@Composable
private fun DeckTopChrome(
    state: SlideState,
    copy: SlideCopy,
    onDispatch: (SlideIntent) -> Unit,
    onTogglePresenter: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
    ) {
        // S13 Home: return to the recent-deck library; the deck session stays
        // alive in the controller/renderer (GoHome only flips the phase).
        SlideIconButton(
            icon = SlideIcons.Home,
            contentDescription = copy.navHome,
            onClick = { onDispatch(SlideIntent.GoHome) },
        )
        Text(
            text = copy.brandTitle,
            fontSize = SlideTokens.BodySmSize,
            fontWeight = SlideTokens.WeightSemibold,
            color = SlideTokens.Ink3,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        val targetLanguageLabel = if (state.language == io.github.boulea7.slidespace.i18n.AppLanguage.ZH) {
            copy.languageSwitchTargetEn
        } else {
            copy.languageSwitchTargetZh
        }
        SlideIconButton(
            icon = SlideIcons.Language,
            contentDescription = targetLanguageLabel,
            onClick = {
                val next = if (state.language == io.github.boulea7.slidespace.i18n.AppLanguage.ZH) {
                    io.github.boulea7.slidespace.i18n.AppLanguage.EN
                } else {
                    io.github.boulea7.slidespace.i18n.AppLanguage.ZH
                }
                onDispatch(SlideIntent.SetLanguage(next))
            },
        )
        SlideIconButton(
            icon = SlideIcons.Presenter,
            contentDescription = copy.navPresenterWindow,
            onClick = onTogglePresenter,
        )
        SlideIconButton(
            icon = SlideIcons.Gear,
            contentDescription = copy.navSettings,
            onClick = onOpenSettings,
        )
    }
}

/** S13 global confirm scrim: cool brand-ink wash, deliberately not black. */
private const val DELETE_CONFIRM_SCRIM_ALPHA: Float = 0.10f

/** Confirm card width as a fraction of the W1 audience frame. */
private const val DELETE_CONFIRM_CARD_WIDTH_FRACTION: Float = 0.55f
