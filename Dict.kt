package com.example.aikeyboard

import android.content.Context

/** Словник для підказок і автовиправлення (слова впорядковані за частотою). */
class Dict(lines: List<String>, private val alphabet: String) {
    private val rank = HashMap<String, Int>(lines.size * 2)
    private val sorted: Array<String>
    private val sortedRank: IntArray
    @Volatile private var user: Set<String> = emptySet()

    init {
        lines.forEachIndexed { i, w -> if (!rank.containsKey(w)) rank[w] = i }
        sorted = rank.keys.sorted().toTypedArray()
        sortedRank = IntArray(sorted.size) { rank[sorted[it]] ?: Int.MAX_VALUE }
    }

    fun setUserWords(w: Set<String>) { user = w }

    fun known(w: String) = rank.containsKey(w) || user.contains(w)

    /** Найчастіші продовження слова. */
    fun complete(prefix: String, n: Int): List<String> {
        var lo = 0
        var hi = sorted.size
        while (lo < hi) {
            val m = (lo + hi) ushr 1
            if (sorted[m] < prefix) lo = m + 1 else hi = m
        }
        // відбираємо n найчастіших без сортування всіх збігів
        val best = arrayOfNulls<String>(n)
        val bestRank = IntArray(n) { Int.MAX_VALUE }
        var i = lo
        while (i < sorted.size && sorted[i].startsWith(prefix)) {
            val w = sorted[i]
            val r = sortedRank[i]
            if (w != prefix && r < bestRank[n - 1]) {
                var j = n - 1
                while (j > 0 && bestRank[j - 1] > r) {
                    bestRank[j] = bestRank[j - 1]; best[j] = best[j - 1]; j--
                }
                bestRank[j] = r; best[j] = w
            }
            i++
        }
        return best.filterNotNull()
    }

    /** Слова на відстані одна правка (видалення, перестановка, заміна, вставка). */
    fun corrections(w: String, n: Int): List<String> {
        val cands = HashSet<String>()
        for (i in 0..w.length) {
            if (i < w.length) cands += w.removeRange(i, i + 1)
            if (i < w.length - 1) cands += w.substring(0, i) + w[i + 1] + w[i] + w.substring(i + 2)
            for (ch in alphabet) {
                if (i < w.length) cands += w.substring(0, i) + ch + w.substring(i + 1)
                cands += w.substring(0, i) + ch + w.substring(i)
            }
        }
        return cands.filter { rank.containsKey(it) }.sortedBy { rank[it] }.take(n)
    }

    companion object {
        fun load(ctx: Context, asset: String, alphabet: String): Dict {
            val lines = ctx.assets.open(asset).bufferedReader().use { it.readLines() }
            return Dict(lines.filter { it.isNotBlank() }, alphabet)
        }
    }
}
