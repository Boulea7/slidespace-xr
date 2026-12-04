package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.app.ports.BookmarkPort
import org.json.JSONArray
import org.json.JSONObject
import java.util.TreeSet

/**
 * Bookmark store for `bookmarks/<sha>.json` (SPEC 5.8):
 * `{schemaVersion:1, pages:[0,3,7]}`. Pages are persisted sorted and
 * de-duplicated; loads return a sorted set.
 */
class BookmarkStore(private val json: JsonAtomicStore) : BookmarkPort {

    override fun load(sha: String): Set<Int> {
        val text = json.readWithRecovery(json.bookmarksDir, sha) ?: return emptySet()
        return parsePages(text)
    }

    override fun save(sha: String, pages: Set<Int>) {
        val sorted = pages.filter { it >= 0 }.distinct().sorted()
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        val array = JSONArray()
        sorted.forEach { page -> array.put(page) }
        root.put("pages", array)
        json.writeAtomic(json.bookmarksDir, sha, root.toString())
    }

    private fun parsePages(text: String): Set<Int> {
        val array = JSONObject(text).optJSONArray("pages") ?: return emptySet()
        val result = TreeSet<Int>()
        for (i in 0 until array.length()) {
            val page = array.optInt(i, INVALID_PAGE)
            if (page >= 0) result.add(page)
        }
        return result
    }

    companion object {
        const val SCHEMA_VERSION: Int = 1
        private const val INVALID_PAGE: Int = -1
    }
}
