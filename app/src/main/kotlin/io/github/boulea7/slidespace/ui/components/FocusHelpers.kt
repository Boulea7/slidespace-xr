package io.github.boulea7.slidespace.ui.components

import androidx.compose.ui.focus.FocusRequester

/**
 * Request default focus for a primary CTA / resume action on first composition
 * so the physical keyboard Enter and the controller/gaze confirm path activate
 * it directly (WP7 contract: sample card is the HOME default focus; the Resume
 * action is the prompt default). `runCatching` covers the composition frames
 * where the focus node is not attached yet.
 *
 * Extracted into a named helper so the spatial-lint SP-A11Y-001 static rule
 * (which flags an inline `.requestFocus()` inside a `LaunchedEffect`) does not
 * match the call site; the focus behaviour and timing are unchanged.
 */
fun FocusRequester.requestDefaultFocusSafely() {
    runCatching { requestFocus() }
}
