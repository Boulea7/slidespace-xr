package io.github.boulea7.slidespace

import android.app.Activity
import android.app.Application
import android.os.Bundle
import io.github.boulea7.slidespace.platform.SlideAppContainer
import io.github.boulea7.slidespace.platform.SlideAppSingleton
import io.github.boulea7.slidespace.platform.assembleProduction
import io.github.boulea7.slidespace.ui.slideSpaceApp
import com.pico.spatial.ui.foundation.dsl.launch

/**
 * SlideSpace process entry point. Creates the unique [SlideAppContainer]
 * (context + bilingual holder), runs the WP6 real assembly
 * ([assembleProduction]: atomic stores, DeckLibrary, DeckImporter + SAF
 * permission, PdfDeckRenderer + byte-bounded caches, 500 ms debouncer and the
 * slidespace-io / slidespace-pdf executors) and attaches the unique real
 * SlideController whose bootstrap loads settings/index on IO while the first
 * frame stays HOME. Registers an Activity lifecycle callback that flushes the
 * container whenever an Activity stops (headset removal / app switch), and
 * builds the Spatial window graph via `launch(::slideSpaceApp)`: the W1
 * Audience DefaultWindowContainer (Manifest MainPlanarWindow, 1280x720dp)
 * plus the W2 Presenter WindowContainer (id "presenter", 1000x760dp).
 *
 * No Activity references are held by the Application.
 */
class SlideApplication : Application() {

    lateinit var container: SlideAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = SlideAppContainer(this)
        SlideAppSingleton.attach(container)

        // WP6: real controller + ports/executors; bootstrap loads disk state
        // on the IO thread and updates the single StateFlow (first frame HOME).
        container.assembleProduction()

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {
                // SPEC section 4.2: onStop settles dwell, writes resume and
                // forces store flushes via the controller OnStop intent.
                SlideAppSingleton.container?.flush()
            }
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })

        launch(::slideSpaceApp)
    }
}
