package io.github.boulea7.slidespace.import

import io.github.boulea7.slidespace.domain.UriKind

/**
 * Descriptor of an import source at the import adapter layer (SPEC 5.2 / 5.7,
 * task WP5). This is the canonical sealed source model consumed by
 * [DeckImporter] and `io.github.boulea7.slidespace.platform.IntentIngress`.
 *
 * The controller-facing `io.github.boulea7.slidespace.app.UriSource` (the WP3
 * port seam used by [io.github.boulea7.slidespace.app.SlideIntent] and
 * [io.github.boulea7.slidespace.app.ports.ImportPort]) is mapped to this model
 * by the production ImportPort adapter; the two hierarchies mirror the frozen
 * [UriKind] values so the state machine and the file pipeline stay decoupled.
 *
 * - [SafDoc]: an `ACTION_OPEN_DOCUMENT` single PDF document. A persistable read
 *   permission is attempted best-effort; failure is recorded, never blocking.
 * - [OneShot]: a one-time `ACTION_VIEW` / `ACTION_SEND` URI. Its bytes are
 *   copied exactly once and the URI is never accessed again.
 * - [AssetSample]: the code-generated original sample deck (S18); [assetPath]
 *   is the canonical generated PDF path inside the private decks directory.
 *
 * `SafTreeChild` (S02 image folder enumeration) is added together with the P1
 * image work package.
 */
sealed class UriSource {

    /** The URI/path string used to open the source stream. */
    abstract val uriString: String

    /** Frozen library `uriKind` value persisted on the deck summary. */
    abstract val kind: UriKind

    /** Single SAF document (`content://...` from OpenDocument). */
    data class SafDoc(override val uriString: String) : UriSource() {
        override val kind: UriKind = UriKind.SAF_DOC
    }

    /** One-shot VIEW/SEND URI read once and copied into the hash store. */
    data class OneShot(override val uriString: String) : UriSource() {
        override val kind: UriKind = UriKind.ONE_SHOT
    }

    /** The built-in original sample deck produced by SamplePdfBuilder. */
    data class AssetSample(val assetPath: String) : UriSource() {
        override val uriString: String = assetPath
        override val kind: UriKind = UriKind.ASSET_SAMPLE
    }
}
