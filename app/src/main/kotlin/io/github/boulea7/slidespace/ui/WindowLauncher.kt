package io.github.boulea7.slidespace.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import com.pico.spatial.ui.platform.containers.SpatialNavigator

/**
 * Runtime window-container launch helpers (WP7, same runCatching pattern as the
 * matrix sibling MusicRoot). The W2 Presenter [PRESENTER_WINDOW_ID] container is
 * declared in the Spatial graph but opened on demand from W1; every SDK call is
 * wrapped so a missing navigator / already-open container can never crash the
 * show. The controller's `presenterOpen` flag is dispatched by the caller
 * alongside these calls.
 */
object WindowLauncher {

    /** Open the fixed-id W2 presenter container (id and instance key match). */
    fun openPresenterWindow(navigator: SpatialNavigator?) {
        runCatching {
            navigator?.openWindowContainer(PRESENTER_WINDOW_ID, PRESENTER_WINDOW_ID, Bundle())
        }
    }

    /** Close the W2 presenter container; idempotent and safe when absent. */
    fun closePresenterWindow(navigator: SpatialNavigator?) {
        runCatching {
            navigator?.closeWindowContainer(PRESENTER_WINDOW_ID, PRESENTER_WINDOW_ID)
        }
    }

    /**
     * Open the public source repository in the system browser. The app declares
     * no INTERNET permission; the browser handles the network intent.
     */
    fun openRepository(context: Context) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SLIDESPACE_REPO_URL)))
        }
    }
}

/** Public repository / feedback base URL (publisher Boulea7). */
const val SLIDESPACE_REPO_URL: String = "https://github.com/Boulea7/slidespace-xr"
