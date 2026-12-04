package io.github.boulea7.slidespace.platform

import android.net.Uri
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * SAF PDF picker seam for the Compose surfaces (task WP5; consumed by the WP7
 * Home/ImportBar UI). The production [SlideActivity] implements this with
 * `ActivityResultContracts.OpenDocument()` restricted to `application/pdf`.
 *
 * UI code can obtain it either via `LocalSlidePdfPicker.current` (when the
 * composition is provided by the Activity) or via
 * `LocalContext.current as? SlidePdfPicker`; both resolve to the same
 * Activity instance.
 */
interface SlidePdfPicker {

    /**
     * Launch the system SAF document picker for a single PDF. [onResult] is
     * invoked exactly once with the chosen document URI, or null when the user
     * cancels; the one-shot callback is cleared after delivery so a stale
     * lambda can never fire twice.
     */
    fun launchPdfPicker(onResult: (Uri?) -> Unit)
}

/** Composition local carrying the [SlidePdfPicker]; null outside the Activity. */
val LocalSlidePdfPicker = staticCompositionLocalOf<SlidePdfPicker?> { null }
