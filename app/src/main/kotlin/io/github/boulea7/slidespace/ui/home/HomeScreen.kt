package io.github.boulea7.slidespace.ui.home

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.app.SlideIntent
import io.github.boulea7.slidespace.app.SlideState
import io.github.boulea7.slidespace.app.UriSource
import io.github.boulea7.slidespace.i18n.AppLanguage
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.platform.SlidePdfPicker
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface
import io.github.boulea7.slidespace.ui.components.SlideGlassButton
import io.github.boulea7.slidespace.ui.components.SlideIconButton
import io.github.boulea7.slidespace.ui.components.SlideIcons
import io.github.boulea7.slidespace.ui.components.SlidePrimaryButton
import io.github.boulea7.slidespace.ui.components.requestDefaultFocusSafely
import io.github.boulea7.slidespace.ui.components.slideControlFocusReport

/**
 * W1 HOME surface (WP7 / S01/S03/S18 / S13). Top brand row with the bilingual
 * language switch (target language name, ≥60dp), the settings gear (WP8
 * Subwindow) and the presenter-window launcher (P). The main area offers the
 * primary SAF PDF CTA and the large original-sample card (default focus,
 * Enter → OpenSample); when the library is non-empty the S13
 * [RecentDeckShelf] lists recent decks with relative meta and per-row delete.
 * A dismissible one-line guide bar and the import progress bar complete the
 * surface.
 */
@Composable
fun HomeScreenContent(
    state: SlideState,
    copy: SlideCopy,
    onDispatch: (SlideIntent) -> Unit,
    picker: SlidePdfPicker?,
    onOpenPresenter: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(SlideTokens.Space32),
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space20),
    ) {
        HomeTopBar(
            state = state,
            copy = copy,
            onDispatch = onDispatch,
            onOpenPresenter = onOpenPresenter,
            onOpenSettings = onOpenSettings,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // S13: a non-empty library widens the content column to fit the
            // three-column meta rows and uses the "pick a recent deck" title;
            // the empty path keeps the original 780dp centered hero layout.
            val hasDecks = state.decks.isNotEmpty()
            Column(
                modifier = Modifier
                    .widthIn(max = if (hasDecks) HOME_LIBRARY_MAX_WIDTH_DP.dp else HOME_EMPTY_MAX_WIDTH_DP.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(
                    if (hasDecks) SlideTokens.Space12 else SlideTokens.Space24,
                ),
            ) {
                Text(
                    text = if (hasDecks) copy.homeHasDecksTitle else copy.homeEmptyTitle,
                    fontSize = SlideTokens.DisplaySize,
                    fontWeight = SlideTokens.WeightBold,
                    color = SlideTokens.BrandInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = SlideTokens.Space16),
                )

                SlidePrimaryButton(
                    text = copy.openPdf,
                    leadingIcon = SlideIcons.Pdf,
                    onClick = {
                        picker?.launchPdfPicker { uri: Uri? ->
                            if (uri != null) {
                                onDispatch(SlideIntent.OpenPdf(UriSource.SafDoc(uri.toString())))
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp),
                )

                SampleDeckCard(
                    copy = copy,
                    onOpenSample = { onDispatch(SlideIntent.OpenSample) },
                )

                if (hasDecks) {
                    RecentDeckShelf(
                        decks = state.decks,
                        copy = copy,
                        onOpen = { id -> onDispatch(SlideIntent.OpenDeck(id)) },
                        onDelete = { id -> onDispatch(SlideIntent.DeleteDeck(id)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                state.importProgress?.let { progress ->
                    ImportBar(progress = progress, copy = copy, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        if (!state.settings.guideBarDismissed) {
            GuideBar(
                copy = copy,
                onDismiss = {
                    onDispatch(SlideIntent.UpdateSettings(state.settings.copy(guideBarDismissed = true)))
                },
            )
        }
    }
}

/** Top brand / language / settings / presenter row. */
@Composable
private fun HomeTopBar(
    state: SlideState,
    copy: SlideCopy,
    onDispatch: (SlideIntent) -> Unit,
    onOpenPresenter: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
    ) {
        BrandMark()
        Text(
            text = copy.brandTitle,
            fontSize = SlideTokens.TitleSize,
            fontWeight = SlideTokens.WeightSemibold,
            color = SlideTokens.Ink1,
            maxLines = 1,
        )
        Box(modifier = Modifier.weight(1f))
        val targetLanguageLabel = if (state.language == AppLanguage.ZH) {
            copy.languageSwitchTargetEn
        } else {
            copy.languageSwitchTargetZh
        }
        SlideGlassButton(
            text = targetLanguageLabel,
            leadingIcon = SlideIcons.Language,
            contentDescription = targetLanguageLabel,
            onClick = {
                val next = if (state.language == AppLanguage.ZH) AppLanguage.EN else AppLanguage.ZH
                onDispatch(SlideIntent.SetLanguage(next))
            },
        )
        SlideIconButton(
            icon = SlideIcons.Gear,
            contentDescription = copy.navSettings,
            onClick = onOpenSettings,
        )
        SlidePrimaryButton(
            text = copy.navPresenterWindow,
            leadingIcon = SlideIcons.Presenter,
            onClick = onOpenPresenter,
        )
    }
}

/** Original sample deck hero card; default focus so Enter opens it. */
@Composable
private fun SampleDeckCard(
    copy: SlideCopy,
    onOpenSample: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val interaction = remember { MutableInteractionSource() }
    LaunchedEffect(Unit) {
        focusRequester.requestDefaultFocusSafely()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .slideControlFocusReport()
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusWindow),
                fill = SlideTokens.GlassWindow,
                elevation = SlideTokens.ShadowPanelElevation,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onOpenSample,
            )
            .padding(SlideTokens.Space24),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space20),
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .slideGlassSurface(
                    shape = RoundedCornerShape(SlideTokens.RadiusIcon),
                    fill = SlideTokens.BrandSoft,
                    elevation = SlideTokens.ShadowControlElevation,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SlideIcons.Sample,
                contentDescription = null,
                tint = SlideTokens.BrandInk,
                modifier = Modifier.size(40.dp),
            )
        }
        Text(
            text = copy.homeOpenSample,
            fontSize = SlideTokens.SectionSize,
            fontWeight = SlideTokens.WeightSemibold,
            color = SlideTokens.BrandInk,
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(SlideTokens.BrandInk),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SlideIcons.Next,
                contentDescription = null,
                tint = SlideTokens.InkOnBrand,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** One-line dismissible gaze/keyboard guide bar. */
@Composable
private fun GuideBar(
    copy: SlideCopy,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusPill),
                fill = SlideTokens.GlassPill,
                elevation = SlideTokens.ShadowChromeElevation,
            )
            .padding(start = SlideTokens.Space20, end = SlideTokens.Space12, top = SlideTokens.Space8, bottom = SlideTokens.Space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(SlideTokens.LaserCyan),
        )
        Text(
            text = copy.guideBar,
            fontSize = SlideTokens.BodySmSize,
            fontWeight = SlideTokens.WeightMedium,
            color = SlideTokens.Ink2,
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        SlideGlassButton(
            text = copy.guideDismiss,
            onClick = onDismiss,
        )
    }
}

/** Small original brand tile: white glass square with a cyan laser dot. */
@Composable
private fun BrandMark() {
    Box(
        modifier = Modifier
            .size(56.dp)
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

/** Empty-library hero column width (unchanged S01/S03 layout). */
private const val HOME_EMPTY_MAX_WIDTH_DP: Int = 780

/** Non-empty library column width: fits the shelf rows with full meta lines. */
private const val HOME_LIBRARY_MAX_WIDTH_DP: Int = 1080
