package io.github.boulea7.slidespace.platform

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.activity.result.contract.ActivityResultContracts
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import io.github.boulea7.slidespace.app.SlideIntent
import io.github.boulea7.slidespace.app.UriSource as AppUriSource
import io.github.boulea7.slidespace.import.UriSource as PipelineUriSource

/**
 * The single Spatial entry Activity (PICO Spatial SDK 6.3.4
 * [SpatialLaunchActivity], a FragmentActivity subclass). The manifest declares
 * singleTask plus the full configChanges set so configuration changes never
 * recreate the window graph.
 *
 * Android 13+ predictive/back invocations (system back gesture, controller
 * B/Y and the Esc key routed by the Compose key handler) are delegated to the
 * process container's back priority chain
 * ([io.github.boulea7.slidespace.app.SlideController.handleBack]): IME ->
 * top overlay -> settings subwindow -> presenter window -> audience root.
 * When nothing consumes the back action the Activity finishes.
 *
 * WP5 adds the two PDF ingress paths (SPEC 3.4 / S01):
 * - the SAF `ACTION_OPEN_DOCUMENT` launcher ([launchPdfPicker], mime
 *   `application/pdf`) used by the Home/ImportBar CTA (WP7);
 * - cold/warm `ACTION_VIEW`/`ACTION_SEND` intents classified by
 *   [IntentIngress] and dispatched as [SlideIntent.OpenPdf] to the container
 *   controller.
 */
class SlideActivity : SpatialLaunchActivity(), SlidePdfPicker {

    private var backCallback: OnBackInvokedCallback? = null

    /** One-shot callback for the active SAF picker launch; cleared on delivery. */
    @Volatile
    private var pendingPdfCallback: ((Uri?) -> Unit)? = null

    /**
     * Registered as a field (before STARTED) per the Activity Result contract.
     * `OpenDocument` returns the chosen content URI or null on cancel; the
     * P0 mime array contains exactly `application/pdf`.
     */
    private val pdfPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        val callback = pendingPdfCallback
        pendingPdfCallback = null
        callback?.invoke(uri)
    }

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

        // Cold-start VIEW/SEND PDF ingress (the launcher intent is the
        // Activity's initial intent).
        routeIngressIntent(intent)
    }

    /**
     * Warm-start ingress for `singleTask`: a new VIEW/SEND intent is delivered
     * here instead of recreating the Activity. Replace the activity intent so
     * later reads of `intent` see the latest one, then classify and dispatch.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        routeIngressIntent(intent)
    }

    override fun launchPdfPicker(onResult: (Uri?) -> Unit) {
        // Replace any stale one-shot callback; the launcher contract delivers
        // exactly one result per launch.
        pendingPdfCallback = onResult
        pdfPickerLauncher.launch(arrayOf(PDF_MIME))
    }

    /**
     * API 32 (Android 12L) has no OnBackInvokedDispatcher; route the legacy
     * back key through the same priority chain as the API 33+ callback. On
     * API 33+ the registered OnBackInvokedCallback owns system back and this
     * override is not invoked.
     */
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val handled = SlideAppSingleton.container?.controller?.handleBack() ?: false
        if (!handled) super.onBackPressed()
    }

    /**
     * Classify [intent] with the pure [IntentIngress] and forward a PDF source
     * to the unique controller. When no controller is attached yet (WP1 shell
     * / tests) the call is a safe no-op; WP6 attaches the production
     * controller before the window graph is used.
     */
    private fun routeIngressIntent(intent: Intent?) {
        val source = IntentIngress.classify(
            action = intent?.action,
            dataString = intent?.dataString,
            mimeType = intent?.type,
        ) ?: return
        val appSource = when (source) {
            is PipelineUriSource.SafDoc -> AppUriSource.SafDoc(source.uriString)
            is PipelineUriSource.OneShot -> AppUriSource.OneShot(source.uriString)
            // AssetSample is never produced by an external intent.
            is PipelineUriSource.AssetSample -> return
        }
        SlideAppSingleton.container?.controller?.dispatch(SlideIntent.OpenPdf(appSource))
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

    private companion object {
        const val PDF_MIME: String = "application/pdf"
    }
}
