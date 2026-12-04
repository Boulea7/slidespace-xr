package io.github.boulea7.slidespace.render

import android.graphics.Bitmap

/**
 * Bucketed bitmap reuse pool (SPEC 5.6, task WP6).
 *
 * Bitmaps are keyed by `width x height x [Bitmap.Config]`; each bucket keeps
 * at most [MAX_PER_BUCKET] reusable bitmaps. [obtain] returns a pooled bitmap
 * when one is available (the PdfRenderer fully overwrites every pixel on
 * render, so no erase is needed) or creates a fresh one. [recycle] returns a
 * bitmap to its bucket when there is room and it still matches; otherwise it
 * is recycled immediately. [clear] recycles every pooled bitmap.
 *
 * All methods are synchronized; the pool is touched from the `slidespace-pdf`
 * executor (put/eviction) and from cache clear. Never pool HARDWARE config
 * bitmaps — the renderer only creates ARGB_8888 / RGB_565.
 */
class BitmapPool(
    private val maxPerBucket: Int = MAX_PER_BUCKET,
) {

    private val lock = Any()
    private val buckets = LinkedHashMap<Key, ArrayDeque<Bitmap>>()

    /** Obtain a bitmap of the exact [width]/[height]/[config], reusing a pooled one. */
    fun obtain(width: Int, height: Int, config: Bitmap.Config): Bitmap = synchronized(lock) {
        val key = Key(width, height, config)
        val queue = buckets[key]
        if (queue != null) {
            while (queue.isNotEmpty()) {
                val candidate = queue.removeLast()
                if (!candidate.isRecycled &&
                    candidate.width == width &&
                    candidate.height == height &&
                    candidate.config == config
                ) {
                    return@synchronized candidate
                }
                runCatching { candidate.recycle() }
            }
        }
        Bitmap.createBitmap(width, height, config)
    }

    /** Return [bitmap] to its bucket, or recycle it when the bucket is full/invalid. */
    fun recycle(bitmap: Bitmap?) {
        if (bitmap == null) return
        synchronized(lock) {
            if (bitmap.isRecycled) return
            val config = bitmap.config ?: Bitmap.Config.ARGB_8888
            val key = Key(bitmap.width, bitmap.height, config)
            val queue = buckets.getOrPut(key) { ArrayDeque() }
            if (queue.size >= maxPerBucket) {
                runCatching { bitmap.recycle() }
                return
            }
            queue.addLast(bitmap)
        }
    }

    /** Recycle and drop every pooled bitmap (Clear all data / shutdown). */
    fun clear() = synchronized(lock) {
        buckets.values.forEach { queue ->
            queue.forEach { bitmap -> runCatching { bitmap.recycle() } }
            queue.clear()
        }
        buckets.clear()
    }

    /** Number of bitmaps currently held in pools (tests/diagnostics). */
    fun pooledCount(): Int = synchronized(lock) {
        buckets.values.sumOf { it.size }
    }

    private data class Key(
        val width: Int,
        val height: Int,
        val config: Bitmap.Config,
    )

    companion object {
        /** Maximum reusable bitmaps per width x height x config bucket. */
        const val MAX_PER_BUCKET: Int = 4
    }
}
