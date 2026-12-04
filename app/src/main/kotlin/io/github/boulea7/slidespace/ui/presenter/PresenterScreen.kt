package io.github.boulea7.slidespace.ui.presenter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.app.InputSource
import io.github.boulea7.slidespace.app.PointerTool
import io.github.boulea7.slidespace.app.SlideIntent
import io.github.boulea7.slidespace.app.SlideState
import io.github.boulea7.slidespace.app.ports.HapticPort
import io.github.boulea7.slidespace.app.ports.NoopHapticPort
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.audience.PageImageProvider
import io.github.boulea7.slidespace.ui.components.SlideIconButton
import io.github.boulea7.slidespace.ui.components.SlideIcons
import io.github.boulea7.slidespace.ui.components.SlidePrimaryButton
import io.github.boulea7.slidespace.ui.input.LocalSlideKeyContext
import io.github.boulea7.slidespace.ui.input.SlideKeyContext
import io.github.boulea7.slidespace.ui.input.slideKeyPreview

/**
 * W2 Presenter inner tree (WP8 / S05–S09). Pure Compose only (no Spatial
 * container API), so Roborazzi injects a fixture [SlideState] and renders the
 * real 1000x760dp tree. SlideRoot's presenter `WindowContainer` collects the same
 * controller state and calls this; closing the window never stops the
 * controller/timer/renderer/cache.
 *
 * Layout: title bar (localized `Presenter · {name}` + close); left 62% current
 * page pane + next-page thumb and next button; right rail timer card + notes
 * editor; bottom thumbnail strip. The root reuses [slideKeyPreview] with the
 * notes focus state so T/R/P/Esc and arrows follow the frozen router.
 */
@Composable
fun PresenterScreenContent(
    state: SlideState,
    copy: SlideCopy,
    onDispatch: (SlideIntent) -> Unit,
    imageProvider: PageImageProvider,
    onClosePresenter: () -> Unit = {},
    onBack: () -> Unit = {},
    haptics: HapticPort = NoopHapticPort,
    keyContext: SlideKeyContext = remember { SlideKeyContext() },
    initialBookmarkPanelOpen: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = state.settings.hapticsEnabled
    // S11 bookmark list overlay; the screenshot seam opens it directly.
    var bookmarkPanelOpen by remember { mutableStateOf(initialBookmarkPanelOpen) }
    // Edge cues at the wiring layer; the pure children only dispatch intents.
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

    CompositionLocalProvider(LocalSlideKeyContext provides keyContext) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(SlideTokens.Paper1, SlideTokens.Paper0)),
            )
            .slideKeyPreview(
                keyContext = keyContext,
                currentPoint = { state.laserPoint },
                currentTool = { state.pointerTool },
                pageCount = { state.pageCount },
                dispatch = dispatchWithHaptics,
                onTogglePresenter = onClosePresenter,
                onOpenSettings = { onDispatch(SlideIntent.SetSettingsOpen(true)) },
                // Esc closes the bookmark panel first; otherwise the window back chain.
                onBack = {
                    if (bookmarkPanelOpen) bookmarkPanelOpen = false else onBack()
                },
                // The presenter window only exists for an open deck session;
                // after S13 GoHome the W2 window may still show the preserved
                // session, but its flip routes stay tied to the deck presence.
                deckActive = { state.deck != null },
            ),
    ) {
        if (state.deck == null) {
            EmptyPresenter(copy = copy, onClosePresenter = onClosePresenter)
            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(SlideTokens.Space24),
            verticalArrangement = Arrangement.spacedBy(SlideTokens.Space16),
        ) {
            PresenterTitleBar(
                state = state,
                copy = copy,
                onClosePresenter = onClosePresenter,
                bookmarkPanelOpen = bookmarkPanelOpen,
                onToggleBookmarkPanel = { bookmarkPanelOpen = !bookmarkPanelOpen },
                onToggleCurrentBookmark = {
                    dispatchWithHaptics(SlideIntent.ToggleBookmark)
                },
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
            ) {
                // Left ~62%: current page + next preview / next action.
                Column(
                    modifier = Modifier
                        .weight(1.62f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(SlideTokens.Space16),
                ) {
                    CurrentPagePane(
                        state = state,
                        copy = copy,
                        imageProvider = imageProvider,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
                    ) {
                        NextPageThumb(state = state, copy = copy, imageProvider = imageProvider)
                        // Width-weighted direct child: no fillMaxHeight here,
                        // otherwise this wrap Row would inflate to the body's max
                        // height and starve the weighted CurrentPagePane above.
                        SlidePrimaryButton(
                            text = copy.nextPage,
                            leadingIcon = SlideIcons.Next,
                            onClick = {
                                dispatchWithHaptics(
                                    SlideIntent.Flip(delta = 1, source = InputSource.POINTER),
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp),
                        )
                    }
                }

                // Right rail: timer + notes.
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(SlideTokens.Space16),
                ) {
                    TimerCard(
                        state = state,
                        copy = copy,
                        onDispatch = dispatchWithHaptics,
                        haptics = haptics,
                        hapticsEnabled = hapticsEnabled,
                    )
                    NotesEditor(
                        notesDraft = state.notesDraft,
                        copy = copy,
                        savedAtMs = state.notesSavedAtMs,
                        onNotesChanged = { text -> dispatchWithHaptics(SlideIntent.NotesChanged(text)) },
                        onSaveNow = { dispatchWithHaptics(SlideIntent.SaveNotesNow) },
                        onFocusChanged = { focused -> keyContext.setTextFocused(focused) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            ThumbnailStrip(
                state = state,
                copy = copy,
                imageProvider = imageProvider,
                onJump = { index -> dispatchWithHaptics(SlideIntent.JumpTo(index)) },
                bookmarkedPages = state.bookmarks,
            )
        }

        // S11 bookmark list overlay: TopEnd under the title bar; jumps close
        // the panel, removals keep it open so the list updates live.
        if (bookmarkPanelOpen) {
            BookmarkPanel(
                bookmarks = state.bookmarks,
                pageCount = state.pageCount,
                copy = copy,
                onJump = { index ->
                    dispatchWithHaptics(SlideIntent.JumpTo(index))
                    bookmarkPanelOpen = false
                },
                onRemove = { index ->
                    dispatchWithHaptics(SlideIntent.ToggleBookmarkAt(index))
                },
                onClose = { bookmarkPanelOpen = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = BOOKMARK_PANEL_TOP_DP.dp, end = SlideTokens.Space24),
            )
        }
    }
    }
}

/**
 * Title bar with the localized presenter title, the S11 current-page bookmark
 * toggle (solid BrandInk selected state when the current page is bookmarked),
 * the bookmark-list panel opener with the persisted-count corner badge, and
 * the close-window button.
 */
@Composable
private fun PresenterTitleBar(
    state: SlideState,
    copy: SlideCopy,
    onClosePresenter: () -> Unit,
    bookmarkPanelOpen: Boolean,
    onToggleBookmarkPanel: () -> Unit,
    onToggleCurrentBookmark: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.GapMin),
    ) {
        Box(
            modifier = Modifier
                .padding(end = SlideTokens.Space4)
                .size(40.dp)
                .background(SlideTokens.LaserCyan, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .background(SlideTokens.Paper2, CircleShape),
            )
        }
        Text(
            text = CopyFormat.format(copy.presenterTitle, "name" to (state.deck?.sourceName ?: copy.brandTitle)),
            fontSize = SlideTokens.SectionSize,
            fontWeight = SlideTokens.WeightSemibold,
            color = SlideTokens.Ink1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        SlideIconButton(
            icon = SlideIcons.Bookmark,
            contentDescription = copy.bookmarkToggle,
            onClick = onToggleCurrentBookmark,
            selected = state.currentIndex in state.bookmarks,
        )
        Box {
            SlideIconButton(
                icon = SlideIcons.BookmarkList,
                contentDescription = copy.bookmarkPanelTitle,
                onClick = onToggleBookmarkPanel,
                selected = bookmarkPanelOpen,
            )
            if (state.bookmarks.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = BOOKMARK_BADGE_OFFSET_DP.dp, y = -BOOKMARK_BADGE_OFFSET_DP.dp)
                        .size(BOOKMARK_COUNT_BADGE_DP.dp)
                        .clip(CircleShape)
                        .background(SlideTokens.BrandInk)
                        .border(
                            width = 1.5.dp,
                            color = SlideTokens.Paper2,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = state.bookmarks.size.toString(),
                        fontSize = BOOKMARK_BADGE_FONT_SP.sp,
                        fontWeight = SlideTokens.WeightBold,
                        color = SlideTokens.InkOnBrand,
                        maxLines = 1,
                    )
                }
            }
        }
        SlideIconButton(
            icon = SlideIcons.Close,
            contentDescription = copy.presenterClose,
            onClick = onClosePresenter,
        )
    }
}

/** Shown when W2 is opened without an active deck (e.g. from the HOME CTA). */
@Composable
private fun EmptyPresenter(copy: SlideCopy, onClosePresenter: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(SlideTokens.Space48),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = copy.shellPresenterHint,
            fontSize = SlideTokens.BodySize,
            fontWeight = SlideTokens.WeightMedium,
            color = SlideTokens.Ink2,
            modifier = Modifier.padding(bottom = SlideTokens.Space24),
        )
        SlidePrimaryButton(text = copy.presenterClose, leadingIcon = SlideIcons.Close, onClick = onClosePresenter)
    }
}

private const val BOOKMARK_PANEL_TOP_DP: Int = 88
private const val BOOKMARK_COUNT_BADGE_DP: Int = 18
private const val BOOKMARK_BADGE_OFFSET_DP: Int = 6
private const val BOOKMARK_BADGE_FONT_SP: Int = 10
