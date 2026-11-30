package com.nevesware.robopet

import java.text.Normalizer
import java.util.Locale

object TextNorm {
    private val marks = Regex("\\p{Mn}+")
    private val nonWord = Regex("[^a-z0-9: ]")
    private val spaces = Regex("\\s+")

    /** "Abre o WhatsApp, por favor!" -> "abre o whatsapp por favor" */
    fun normalize(s: String): String {
        val noAccents = Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD).replace(marks, "")
        return noAccents.replace(nonWord, " ").replace(spaces, " ").trim()
    }

    /** Similaridade 0..1 (Levenshtein). */
    fun similarity(a: String, b: String): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val tmp = dp[j]
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = tmp
            }
        }
        return 1f - dp[b.length].toFloat() / maxOf(a.length, b.length)
    }
}
