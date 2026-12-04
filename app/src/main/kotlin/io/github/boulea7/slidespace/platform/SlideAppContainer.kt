package io.github.boulea7.slidespace.platform

import android.content.Context
import io.github.boulea7.slidespace.i18n.SlideI18n

/**
 * Priority back dispatcher implemented by the future SlideController
 * (confirm cards -> panels -> settings subwindow -> presenter window -> root).
 * Returns true when the back action was consumed; the Activity then finishes
 * only when nothing handled it.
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
 * WP1 holds the Android context and the bilingual [i18n] holder. The single
 * SlideController (with stores / renderer / timer) is assembled in later work
 * packages and attached as [controller]; until then it is null and [flush] is
 * a no-op.
 */
class SlideAppContainer(appContext: Context) {

    val appContext: Context = appContext.applicationContext

    /** Bilingual string table + language StateFlow (S16 base). */
    val i18n: SlideI18n = SlideI18n()

    /**
     * The unique process controller / back dispatcher. WP1 has no controller
     * yet; later packages attach the production SlideController here.
     */
    @Volatile
    var controller: SlideBackHandler? = null
        internal set

    /**
     * Lifecycle flush hook (Activity onStop / onDestroy). WP1 has no persisted
     * stores yet; WP5/WP8 wire atomic JSON flush and dwell settlement here.
     */
    fun flush() {
        // No-op in WP1: no stores exist yet.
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
