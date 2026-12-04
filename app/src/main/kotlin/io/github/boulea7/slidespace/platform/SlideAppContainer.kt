package io.github.boulea7.slidespace.platform

import android.content.Context
import io.github.boulea7.slidespace.app.SlideController
import io.github.boulea7.slidespace.i18n.SlideI18n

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
