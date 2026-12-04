package io.github.boulea7.slidespace.domain

/**
 * Deck content kind (SPEC section 8.1 decks-index.json `kind`).
 * - [PDF]: a single canonical PDF copy rendered by PdfDeckRenderer (P0 S01).
 * - [IMAGES]: a multi-image group (P1 S02; folder/multi-select).
 * - [SAMPLE]: the code-generated original SampleDeckContent PDF (P0 S18),
 *   which travels the same copy/hash/render path as user imports.
 */
enum class DeckKind { PDF, IMAGES, SAMPLE }

/**
 * Where a deck's bytes came from (SPEC section 5.7 / 8.1 `uriKind`).
 * - [SAF_DOC]: ACTION_OPEN_DOCUMENT single document (PDF or one image).
 * - [SAF_TREE_CHILD]: an image child enumerated from an ACTION_OPEN_DOCUMENT_TREE.
 * - [ONE_SHOT]: a one-time ACTION_VIEW/ACTION_SEND URI read once and copied.
 * - [ASSET_SAMPLE]: the on-device code-generated sample deck.
 */
enum class UriKind { SAF_DOC, SAF_TREE_CHILD, ONE_SHOT, ASSET_SAMPLE }
