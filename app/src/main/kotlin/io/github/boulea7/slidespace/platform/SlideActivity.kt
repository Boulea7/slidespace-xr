package io.github.boulea7.slidespace.platform

import android.os.Build
import android.os.Bundle
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity

/**
 * The single Spatial entry Activity (PICO Spatial SDK 6.3.4
 * [SpatialLaunchActivity], a FragmentActivity subclass). The manifest declares
 * singleTask plus the full configChanges set so configuration changes never
 * recreate the window graph.
 *
 * Android 13+ predictive/back invocations (system back gesture, controller
 * B/Y and the Esc key routed by the Compose key handler) are delegated to the
 * process container's back priority chain
 * ([SlideBackHandler.handleBack]): IME -> top overlay -> settings subwindow ->
 * presenter window -> audience root. When nothing consumes the back action the
 * Activity finishes.
 *
 * SAF / Intent ingress pickers are added by the import work package; this WP1
 * shell only owns the back callback and lifecycle flush.
 */
class SlideActivity : SpatialLaunchActivity() {

    private var backCallback: OnBackInvokedCallback? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val callback = OnBackInvokedCallback {
                val handled = SlideAppSingleton.container?.controller?.handleBack() ?: false
                if (!handled) {
                    finish()
                }
            }
            backCallback = callback
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                callback,
            )
        }
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val callback = backCallback
            if (callback != null) {
                try {
                    onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback)
                } catch (_: Throwable) {
                    // The dispatcher may already be detached.
                }
                backCallback = null
            }
        }
        // Lifecycle flush hook (dwell settlement / resume / notes in later WPs).
        try {
            SlideAppSingleton.container?.flush()
        } catch (_: Throwable) {
            // Exit path must never throw.
        }
        super.onDestroy()
    }
}
