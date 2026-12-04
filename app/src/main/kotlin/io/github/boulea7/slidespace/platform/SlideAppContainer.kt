package io.github.boulea7.slidespace.platform

import android.content.Context
import io.github.boulea7.slidespace.app.SlideController
import io.github.boulea7.slidespace.app.ports.GatedHapticPort
import io.github.boulea7.slidespace.app.ports.HapticPort
import io.github.boulea7.slidespace.i18n.SlideI18n
import io.github.boulea7.slidespace.spatial.SlideHapticBridge
import io.github.boulea7.slidespace.ui.audience.PageImageProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Priority back dispatcher implemented by the SlideController
 * (confirm cards -> resume prompt -> settings subwindow -> presenter window
 * -> audience root). Returns true when the back action was consumed; the
 * Activity then finishes only when nothing handled it.
 */
interface SlideBackHandler {
    fun handleBack(): Boolean
}

/**
 * Process-wide application container (SPEC section 4.2, same shape as the
 * matrix sibling apps). Created once by [io.github.boulea7.slidespace.SlideApplication]
 * and shared by the Audience window, the Presenter window and the Settings
 * subwindow.
 *
 * WP1 holds the Android context and the bilingual [i18n] holder. WP5 adds the
 * SAF/Intent ingress routing against [controller]; WP6 performs the real
 * assembly (stores + DeckImporter + PdfDeckRenderer + debouncer + executors)
 * and attaches the unique production [SlideController]. Until then [controller]
 * is null and platform ingress/flush are safe no-ops.
 */
class SlideAppContainer(appContext: Context) {

    val appContext: Context = appContext.applicationContext

    /** Bilingual string table + language StateFlow (S16 base). */
    val i18n: SlideI18n = SlideI18n()

    /**
     * The unique process controller / back dispatcher / intent entry point.
     * The WP6 assembly attaches the production [SlideController]; the Activity
     * routes SAF picker results and VIEW/SEND intents through
     * [SlideController.dispatch].
     */
    @Volatile
    var controller: SlideController? = null
        internal set

    /**
     * WP7 page-image token resolver backed by the WP6 renderer/caches; attached
     * by [assembleProduction]. The W1/W2 inner trees consume it through
     * [io.github.boulea7.slidespace.ui.audience.PageImageProvider].
     */
    @Volatile
    var imageProvider: PageImageProvider? = null
        internal set

    /**
     * Haptic cue seam (WP8 port, WP9 hardware wiring). The delegate is the
     * process-wide [SlideHapticBridge], whose composition-bound delegate is the
     * real PICO controller haptic port once a window tree attaches it (and the
     * no-op port before composition / in Roborazzi). Every cue is gated here by
     * the live `SlideSettings.hapticsEnabled` from the unique controller state;
     * UI wiring layers additionally check the same flag. No android Vibrator is
     * used, so the manifest keeps zero permissions.
     */
    val hapticPort: HapticPort = GatedHapticPort(
        delegate = SlideHapticBridge,
        isEnabled = { controller?.state?.value?.settings?.hapticsEnabled ?: true },
    )

    private val _storageError = MutableStateFlow(false)

    /** True when the private data directory failed the bootstrap writability probe. */
    val storageError: StateFlow<Boolean> = _storageError.asStateFlow()

    /**
     * Retry the data-layout probe after the user frees space / fixes storage.
     * On success the error card dismisses; the already-assembled controller's
     * stores write lazily and do not need reconstruction.
     */
    fun retryStorage() {
        val rootDir = File(appContext.filesDir, AppBootstrap.DATA_DIR_NAME)
        if (AppBootstrap.ensureDataLayout(rootDir).isSuccess) {
            _storageError.value = false
            controller?.bootstrap()
        }
    }

    internal fun setStorageError(value: Boolean) {
        _storageError.value = value
    }

    /**
     * Lifecycle flush hook (Activity onStop / onDestroy). The attached
     * controller settles dwell and forces store flushes via its `OnStop`
     * intent; with no controller (WP1 shell) this is a no-op.
     */
    fun flush() {
        controller?.dispatch(io.github.boulea7.slidespace.app.SlideIntent.OnStop)
    }
}

/** Process singleton accessor for the [SlideAppContainer]. */
object SlideAppSingleton {

    @Volatile
    private var containerRef: SlideAppContainer? = null

    val container: SlideAppContainer?
        get() = containerRef

    fun attach(container: SlideAppContainer) {
        containerRef = container
    }

    /** Non-null access for platform entry points after Application.onCreate. */
    fun require(): SlideAppContainer =
        containerRef ?: error("SlideAppContainer has not been attached")
}
