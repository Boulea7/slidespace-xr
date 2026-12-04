package io.github.boulea7.slidespace.domain

/**
 * Natural (human-aware) file-name ordering for image slide folders (SPEC
 * section 3.4 / 5.7). Digit runs compare by numeric value, so `2.jpg` sorts
 * before `10.jpg`; equal numeric values (e.g. `1.jpg` vs `001.jpg`) resolve by
 * the raw digit run length then lexicographically (canonical shorter form
 * first). Non-digit runs compare case-insensitively. The comparator is a
 * total order and symmetric.
 */
object NaturalOrder {

    /** Compare two file names with natural numeric ordering. */
    fun naturalCompare(a: String, b: String): Int {
        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            val aDigit = a[i].isDigit()
            val bDigit = b[j].isDigit()
            if (aDigit != bDigit) {
                // A digit run meets a non-digit run at the same position: fall
                // back to case-insensitive character order for determinism.
                val cmp = a[i].lowercaseChar().compareTo(b[j].lowercaseChar())
                if (cmp != 0) return cmp
                i++
                j++
                continue
            }

            var ia = i
            while (ia < a.length && a[ia].isDigit() == aDigit) ia++
            var jb = j
            while (jb < b.length && b[jb].isDigit() == bDigit) jb++
            val chunkA = a.substring(i, ia)
            val chunkB = b.substring(j, jb)

            val cmp = if (aDigit) {
                compareNumericChunks(chunkA, chunkB)
            } else {
                chunkA.lowercase().compareTo(chunkB.lowercase())
            }
            if (cmp != 0) return cmp
            i = ia
            j = jb
        }
        return a.length - b.length
    }

    /** Sort names with [naturalCompare]; empty/single-element lists are stable. */
    fun naturalSorted(names: Collection<String>): List<String> =
        names.sortedWith(Comparator { a, b -> naturalCompare(a, b) })

    /**
     * Numeric chunk comparison: value first (leading zeros do not change the
     * value; compare trimmed length then lexicographic), then raw run length
     * (fewer leading zeros / canonical form first), then raw lexicographic.
     */
    private fun compareNumericChunks(a: String, b: String): Int {
        val valueA = a.trimStart('0').ifEmpty { "0" }
        val valueB = b.trimStart('0').ifEmpty { "0" }
        if (valueA.length != valueB.length) return valueA.length - valueB.length
        val byValue = valueA.compareTo(valueB)
        if (byValue != 0) return byValue
        if (a.length != b.length) return a.length - b.length
        return a.compareTo(b)
    }
}
