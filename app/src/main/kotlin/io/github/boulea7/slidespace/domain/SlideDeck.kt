package io.github.boulea7.slidespace.domain

/**
 * A imported/generated slide deck as known to the domain kernel (SPEC 5.2 /
 * 5.7). [id] is the content SHA-256 for single-file decks (or the ordered
 * per-page file-hash digest for image groups); it is the single key under
 * which notes/bookmarks/resume/dwell JSON are stored.
 *
 * @param pageCount number of pages/slides; always >= 1.
 * @param sizeBytes canonical copied byte count.
 */
data class SlideDeck(
    val id: String,
    val kind: DeckKind,
    val sourceName: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val uriKind: UriKind,
) {
    init {
        require(pageCount >= 1) { "SlideDeck.pageCount must be >= 1, was $pageCount" }
        require(id.isNotBlank()) { "SlideDeck.id must not be blank" }
        require(sizeBytes >= 0L) { "SlideDeck.sizeBytes must be >= 0, was $sizeBytes" }
    }
}
