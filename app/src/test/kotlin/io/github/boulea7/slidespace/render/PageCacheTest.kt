package io.github.boulea7.slidespace.render

import android.app.Application
import android.graphics.Bitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric contract tests for [PageCache] (SPEC 5.6, task WP6). Runs with
 * the real native graphics runtime (`test/resources/robolectric.properties`
 * graphicsMode=NATIVE) so real small [Bitmap]s are created and
 * `isRecycled()` is observable. Byte accounting uses an injectable stub meter
 * (each bitmap counts [STUB_BYTES]) so budget/LRU boundaries are deterministic
 * without allocating 48 MB bitmaps; production defaults use
 * `Bitmap.allocationByteCount` and the 48 MB / 16 MB caps.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class PageCacheTest {

    private fun newCache(
        pageLimit: Long = 48L * 1024 * 1024,
        thumbLimit: Long = 16L * 1024 * 1024,
        meter: (Bitmap) -> Int = { STUB_BYTES },
        pool: BitmapPool = BitmapPool(),
    ): PageCache = PageCache(
        pageLimitBytes = pageLimit,
        thumbLimitBytes = thumbLimit,
        byteSizeOf = meter,
        pool = pool,
    )

    private fun bitmap(width: Int = 16, height: Int = 16): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

    @Test
    fun putAndGetAccountBytesAndGetMovesEntryToMru() {
        val cache = newCache(pageLimit = 3_000, thumbLimit = 3_000)
        val b0 = bitmap()
        val b1 = bitmap()
        val b2 = bitmap()
        cache.put(CacheKind.PAGE, 0, b0)
        cache.put(CacheKind.PAGE, 1, b1)
        cache.put(CacheKind.PAGE, 2, b2)

        assertEquals(3_000L, cache.cachedPageBytes)
        assertEquals(3, cache.size(CacheKind.PAGE))

        // Touch index 0 -> it becomes MRU; the next insertion evicts index 1.
        assertNotNull(cache.get(CacheKind.PAGE, 0))
        val b3 = bitmap()
        cache.put(CacheKind.PAGE, 3, b3)

        assertNull("LRU eldest (index 1) must be evicted after MRU touch of 0", cache.get(CacheKind.PAGE, 1))
        assertNotNull(cache.get(CacheKind.PAGE, 0))
        assertNotNull(cache.get(CacheKind.PAGE, 2))
        assertNotNull(cache.get(CacheKind.PAGE, 3))
        assertEquals(3_000L, cache.cachedPageBytes)
        assertEquals(3, cache.size(CacheKind.PAGE))
    }

    @Test
    fun lruEvictionOrderIsEldestFirstAndPoolOverflowRecycles() {
        val cache = newCache(pageLimit = 2_000, thumbLimit = 2_000)
        val bitmaps = (0 until 7).map { bitmap() }
        bitmaps.forEachIndexed { index, bmp -> cache.put(CacheKind.PAGE, index, bmp) }

        // Budget holds the two newest entries (indices 5, 6).
        assertEquals(2, cache.size(CacheKind.PAGE))
        assertNull(cache.get(CacheKind.PAGE, 0))
        assertNull(cache.get(CacheKind.PAGE, 4))
        assertNotNull(cache.get(CacheKind.PAGE, 5))
        assertNotNull(cache.get(CacheKind.PAGE, 6))
        assertEquals(2_000L, cache.cachedPageBytes)

        // The bucket pool holds at most 4 bitmaps; the 5th evicted bitmap is
        // recycled immediately by BitmapPool.recycle overflow handling.
        assertTrue(
            "pool-overflow evicted bitmap must be recycled",
            bitmaps[4].isRecycled,
        )
    }

    @Test
    fun pageAndThumbBudgetsAreIndependent() {
        val cache = newCache(pageLimit = 2_000, thumbLimit = 2_000)
        val pages = (0 until 4).map { bitmap() }
        val thumbs = (0 until 4).map { bitmap(8, 8) }
        pages.forEachIndexed { i, b -> cache.put(CacheKind.PAGE, i, b) }
        thumbs.forEachIndexed { i, b -> cache.put(CacheKind.THUMB, i, b) }

        assertEquals(2_000L, cache.cachedPageBytes)
        assertEquals(2_000L, cache.cachedThumbBytes)
        assertEquals(4_000L, cache.cachedBytes)
        assertEquals(2, cache.size(CacheKind.PAGE))
        assertEquals(2, cache.size(CacheKind.THUMB))

        // Eviction in one kind never touches the other kind's entries.
        assertNull(cache.get(CacheKind.PAGE, 0))
        assertNotNull(cache.get(CacheKind.PAGE, 3))
        assertNull(cache.get(CacheKind.THUMB, 0))
        assertNotNull(cache.get(CacheKind.THUMB, 3))
    }

    @Test
    fun singleBitmapLargerThanWholePoolIsNotCachedAndNotRecycled() {
        val cache = newCache(pageLimit = 1_000, thumbLimit = 1_000, meter = { 5_000 })
        val oversized = bitmap(128, 128)

        val entry = cache.put(CacheKind.PAGE, 0, oversized)

        assertNull("oversized page bypasses the cache", entry)
        assertNull(cache.get(CacheKind.PAGE, 0))
        assertEquals(0L, cache.cachedBytes)
        assertFalse("cache must not recycle a bitmap it did not store", oversized.isRecycled)
        oversized.recycle()
    }

    @Test
    fun inUseEntryIsNotEvictedOrRecycledUntilReleased() {
        val cache = newCache(pageLimit = 3_000, thumbLimit = 3_000)
        val b0 = bitmap()
        val b1 = bitmap()
        val b2 = bitmap()
        cache.put(CacheKind.PAGE, 0, b0)
        cache.put(CacheKind.PAGE, 1, b1)
        cache.put(CacheKind.PAGE, 2, b2)

        cache.markInUse(CacheKind.PAGE, 0)
        cache.markPublished(CacheKind.PAGE, 0)

        // Force one more insertion past budget; the in-use eldest (index 0)
        // must be skipped and index 1 evicted instead.
        cache.put(CacheKind.PAGE, 3, bitmap())

        val inUseEntry = cache.get(CacheKind.PAGE, 0)
        assertNotNull(inUseEntry)
        assertTrue(inUseEntry!!.inUse)
        assertFalse("in-use bitmap must not be recycled", b0.isRecycled)
        assertNull(cache.get(CacheKind.PAGE, 1))
        assertFalse("evicted non-in-use bitmap goes to the pool, not recycled yet", b1.isRecycled)

        // After release the entry is no longer protected; clear() recycles all.
        cache.releaseBitmap(CacheKind.PAGE, 0)
        assertFalse(cache.get(CacheKind.PAGE, 0)!!.inUse)
        cache.clear()
        assertTrue(b0.isRecycled)
        assertTrue(b1.isRecycled)
        assertTrue(b2.isRecycled)
    }

    @Test
    fun clearRecyclesCachedAndPooledBitmapsAndResetsBytes() {
        val pool = BitmapPool()
        val cache = newCache(pageLimit = 2_000, thumbLimit = 2_000, pool = pool)
        val all = (0 until 6).map { bitmap() }
        all.forEachIndexed { i, b -> cache.put(CacheKind.PAGE, i, b) }
        val thumb = bitmap(8, 8)
        cache.put(CacheKind.THUMB, 0, thumb)

        assertTrue(cache.cachedBytes > 0)
        assertTrue(pool.pooledCount() > 0)

        cache.clear()

        assertEquals(0L, cache.cachedBytes)
        assertEquals(0, cache.size(CacheKind.PAGE))
        assertEquals(0, cache.size(CacheKind.THUMB))
        assertEquals(0, pool.pooledCount())
        all.forEach { assertTrue("every page bitmap recycled after clear", it.isRecycled) }
        assertTrue(thumb.isRecycled)
    }

    @Test
    fun replaceSameIndexReleasesOldEntryAndKeepsNew() {
        val pool = BitmapPool()
        val cache = newCache(pageLimit = 10_000, thumbLimit = 10_000, pool = pool)
        val first = bitmap()
        val second = bitmap()
        val firstEntry = cache.put(CacheKind.PAGE, 0, first)!!
        cache.markInUse(CacheKind.PAGE, 0)

        // Re-render same index while the old bitmap is still in use: the map
        // slot is replaced but the old token stays alive until releaseEntry.
        val secondEntry = cache.put(CacheKind.PAGE, 0, second)!!
        assertEquals(second, cache.get(CacheKind.PAGE, 0)!!.bitmap)
        assertFalse(first.isRecycled)

        // Releasing the orphaned old token hands it to the reuse pool.
        cache.releaseEntry(firstEntry)
        assertEquals(1, pool.pooledCount())
        assertFalse(first.isRecycled)
        assertFalse(second.isRecycled)

        // Clear recycles the pooled orphan and the current entry.
        cache.releaseBitmap(CacheKind.PAGE, 0)
        cache.clear()
        assertTrue(first.isRecycled)
        assertTrue(second.isRecycled)
    }

    private companion object {
        const val STUB_BYTES: Int = 1_000
    }
}
