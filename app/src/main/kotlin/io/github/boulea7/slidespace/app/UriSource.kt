package io.github.boulea7.slidespace.app

/**
 * Descriptor of an import source (SPEC sections 5.2 / 5.7). The WP3 controller
 * only depends on this sealed descriptor; the import adapter work package maps
 * each variant to ContentResolver/SAF access and the canonical copy/hash flow.
 *
 * The four variants mirror the frozen `UriKind` values on
 * [io.github.boulea7.slidespace.domain.DeckSummary]:
 * - [SafDoc]: `ACTION_OPEN_DOCUMENT` single document (PDF or one image);
 * - [SafTreeChild]: an image child enumerated from an `ACTION_OPEN_DOCUMENT_TREE`;
 * - [OneShot]: a one-time `ACTION_VIEW`/`ACTION_SEND` URI read once;
 * - [AssetSample]: the code-generated original sample deck (no URI access).
 */
sealed interface UriSource {

    /** Single SAF document URI (e.g. `content://.../document/...`). */
    data class SafDoc(val uri: String) : UriSource

    /** A child document URI inside a granted tree; [treeUri] is the tree root. */
    data class SafTreeChild(val uri: String, val treeUri: String = "") : UriSource

    /** One-shot VIEW/SEND URI; the bytes are copied once and never re-accessed. */
    data class OneShot(val uri: String) : UriSource

    /** The built-in original sample deck produced by SampleDeckContent/SamplePdfBuilder. */
    data object AssetSample : UriSource
}
