package io.github.boulea7.slidespace.render

import android.graphics.Bitmap

/** Cache kind for the two independent byte budgets (SPEC 5.6). */
enum class CacheKind { PAGE, THUMB }

/**
 * One cached rendered page/thumbnail.
 *
 * @param bitmap the rendered bitmap (never HARDWARE config).
 * @param bytes accounted byte size (injectable meter; defaults to
 *   [Bitmap.getAllocationByteCount]).
 * @param published true once the renderer handed the entry to the controller
 *   callback (the bitmap may already be referenced by Compose).
 * @param inUse true while a Compose image is actively referencing the bitmap;
 *   such entries are never evicted/recycled until [PageCache.releaseBitmap].
 */
data class CacheEntry(
    val bitmap: Bitmap,
    val bytes: Int,
    @Volatile var published: Boolean = false,
    @Volatile var inUse: Boolean = false,
)

/**
 * Two byte-bounded access-order LRU caches for full pages (48 MB) and
 * thumbnails (16 MB), backed by a [BitmapPool] for recycled bitmaps (SPEC 5.6,
 * hard rule 5).
 *
 * Discipline:
 * - [put] accounts bytes via the injectable [byteSizeOf] meter (production
 *   uses `Bitmap.allocationByteCount`); after insertion the eldest
 *   non-`inUse` entries are evicted until the kind is within budget.
 * - A single bitmap larger than the whole kind budget is not cached: [put]
 *   returns null and the caller publishes the bitmap directly (the cache does
 *   not recycle it).
 * - [get] moves the entry to MRU via the `accessOrder=true` LinkedHashMap.
 * - Evicted entries that are not in use are recycled or handed to [pool];
 *   in-use entries are skipped by eviction. [releaseBitmap] clears inUse after
 *   PageImage replacement / onDispose; the next eviction may then recycle.
 * - [clear] recycles every cached bitmap and the whole pool (Clear all data).
 *
 * All public methods are synchronized; the renderer calls put/get on the
 * `slidespace-pdf` thread while PageImage release calls arrive on the main
 * thread.
 */
class PageCache(
    private val pageLimitBytes: Long = PAGE_CACHE_BYTES,
    private val thumbLimitBytes: Long = THUMB_CACHE_BYTES,
    private val byteSizeOf: (Bitmap) -> Int = { it.allocationByteCount },
    private val pool: BitmapPool = BitmapPool(),
) {

    private val lock = Any()

    // accessOrder=true: iteration and get() move entries to MRU.
    private val pageEntries = LinkedHashMap<Int, CacheEntry>(INITIAL_CAPACITY, LOAD_FACTOR, true)
    private val thumbEntries = LinkedHashMap<Int, CacheEntry>(INITIAL_CAPACITY, LOAD_FACTOR, true)

    @Volatile
    private var pageBytes: Long = 0L

    @Volatile
    private var thumbBytes: Long = 0L

    /** Accounted bytes in the full-page cache. */
    val cachedPageBytes: Long get() = synchronized(lock) { pageBytes }

    /** Accounted bytes in the thumbnail cache. */
    val cachedThumbBytes: Long get() = synchronized(lock) { thumbBytes }

    /** Total accounted bytes across both caches. */
    val cachedBytes: Long get() = synchronized(lock) { pageBytes + thumbBytes }

    /** Number of entries in one kind (tests/diagnostics). */
    fun size(kind: CacheKind): Int = synchronized(lock) { mapFor(kind).size }

    /**
     * Insert/replace [bitmap] at [index]. Returns the stored [CacheEntry], or
     * null when the bitmap alone exceeds the kind budget (caller publishes
     * directly and owns the bitmap lifecycle).
     */
    fun put(kind: CacheKind, index: Int, bitmap: Bitmap): CacheEntry? = synchronized(lock) {
        val bytes = byteSizeOf(bitmap)
        val limit = limitFor(kind)
        if (bytes > limit) {
            // Oversized single page: never cache; do not recycle (caller owns).
            return@synchronized null
        }
        val map = mapFor(kind)
        map.remove(index)?.let { replaced ->
            subtractBytes(kind, replaced.bytes)
            disposeReplacedLocked(replaced)
        }
        val entry = CacheEntry(bitmap = bitmap, bytes = bytes)
        map[index] = entry
        addBytes(kind, bytes)
        evictToBudgetLocked(kind)
        entry
    }

    /** MRU-touching lookup; null when absent/evicted. */
    fun get(kind: CacheKind, index: Int): CacheEntry? = synchronized(lock) {
        mapFor(kind)[index]
    }

    /** Mark the entry as handed to the UI callback. */
    fun markPublished(kind: CacheKind, index: Int) {
        synchronized(lock) { mapFor(kind)[index]?.published = true }
    }

    /** Mark the entry as actively referenced by a Compose image. */
    fun markInUse(kind: CacheKind, index: Int) {
        synchronized(lock) { mapFor(kind)[index]?.inUse = true }
    }

    /**
     * Release the current entry at [index] after the Compose image was
     * replaced or disposed. Clears inUse so a later eviction can recycle it.
     */
    fun releaseBitmap(kind: CacheKind, index: Int) {
        synchronized(lock) { mapFor(kind)[index]?.inUse = false }
    }

    /**
     * Release a specific token entry (the [CacheEntry] handed to the callback).
     * If it is still the current map entry this only clears inUse; if a newer
     * render replaced it, the orphaned bitmap is recycled/pooled now.
     */
    fun releaseEntry(entry: CacheEntry) {
        synchronized(lock) {
            val currentPage = pageEntries.entries.firstOrNull { it.value === entry }?.key
            val currentThumb = thumbEntries.entries.firstOrNull { it.value === entry }?.key
            when {
                currentPage != null -> entry.inUse = false
                currentThumb != null -> entry.inUse = false
                else -> recycleOrPoolLocked(entry)
            }
        }
    }

    /** Remove one index entry and recycle/pool its bitmap (deck close). */
    fun remove(kind: CacheKind, index: Int) {
        synchronized(lock) {
            mapFor(kind).remove(index)?.let { entry ->
                subtractBytes(kind, entry.bytes)
                recycleOrPoolLocked(entry)
            }
        }
    }

    /** Clear both caches and the bitmap pool, recycling every bitmap. */
    fun clear() {
        synchronized(lock) {
            pageEntries.values.forEach { recycleOrPoolLocked(it) }
            thumbEntries.values.forEach { recycleOrPoolLocked(it) }
            pageEntries.clear()
            thumbEntries.clear()
            pageBytes = 0L
            thumbBytes = 0L
            pool.clear()
        }
    }

    // ------------------------------------------------------------------
    // Internal (caller holds [lock])
    // ------------------------------------------------------------------

    private fun mapFor(kind: CacheKind): LinkedHashMap<Int, CacheEntry> =
        when (kind) {
            CacheKind.PAGE -> pageEntries
            CacheKind.THUMB -> thumbEntries
        }

    private fun limitFor(kind: CacheKind): Long =
        when (kind) {
            CacheKind.PAGE -> pageLimitBytes
            CacheKind.THUMB -> thumbLimitBytes
        }

    private fun addBytes(kind: CacheKind, bytes: Int) {
        when (kind) {
            CacheKind.PAGE -> pageBytes += bytes
            CacheKind.THUMB -> thumbBytes += bytes
        }
    }

    private fun subtractBytes(kind: CacheKind, bytes: Int) {
        when (kind) {
            CacheKind.PAGE -> pageBytes = (pageBytes - bytes).coerceAtLeast(0L)
            CacheKind.THUMB -> thumbBytes = (thumbBytes - bytes).coerceAtLeast(0L)
        }
    }

    /** Evict eldest non-inUse entries until the kind is within its budget. */
    private fun evictToBudgetLocked(kind: CacheKind) {
        val map = mapFor(kind)
        var accounted = if (kind == CacheKind.PAGE) pageBytes else thumbBytes
        val limit = limitFor(kind)
        val iterator = map.entries.iterator() // accessOrder: eldest first
        while (accounted > limit && iterator.hasNext()) {
            val (_, entry) = iterator.next()
            if (entry.inUse) {
                // A bitmap still referenced by Compose cannot be recycled;
                // skip it and try younger entries.
                continue
            }
            iterator.remove()
            accounted -= entry.bytes
            subtractBytes(kind, entry.bytes)
            recycleOrPoolLocked(entry)
        }
    }

    /** A same-index replacement: keep an in-use old entry alive for its token release. */
    private fun disposeReplacedLocked(old: CacheEntry) {
        if (old.inUse) {
            // Orphaned from the index map but still held by the old UI token;
            // releaseEntry() recycles it once Compose disposes the image.
            return
        }
        recycleOrPoolLocked(old)
    }

    private fun recycleOrPoolLocked(entry: CacheEntry) {
        if (entry.bitmap.isRecycled) return
        // Hand to the bucketed pool; the pool recycles overflow itself.
        pool.recycle(entry.bitmap)
    }

    companion object {
        /** Full-page cache budget: 48 MiB (hard rule 5). */
        const val PAGE_CACHE_BYTES: Long = 48L * 1024L * 1024L

        /** Thumbnail cache budget: 16 MiB (hard rule 5). */
        const val THUMB_CACHE_BYTES: Long = 16L * 1024L * 1024L

        private const val INITIAL_CAPACITY: Int = 16
        private const val LOAD_FACTOR: Float = 0.75f
    }
}
