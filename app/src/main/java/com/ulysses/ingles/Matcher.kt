package com.ulysses.ingles

/** Compara o que a pessoa falou com a frase certa, palavra por palavra. */
object Matcher {

    class Result(val score: Int, val wordOk: BooleanArray, val heard: String)

    private val contractions = mapOf(
        "i'm" to "i am", "you're" to "you are", "we're" to "we are", "they're" to "they are",
        "he's" to "he is", "she's" to "she is", "it's" to "it is", "that's" to "that is",
        "what's" to "what is", "where's" to "where is", "how's" to "how is", "there's" to "there is",
        "let's" to "let us", "don't" to "do not", "doesn't" to "does not", "didn't" to "did not",
        "can't" to "can not", "cannot" to "can not", "won't" to "will not", "isn't" to "is not",
        "aren't" to "are not", "wasn't" to "was not", "i'll" to "i will", "you'll" to "you will",
        "i've" to "i have", "i'd" to "i would", "okay" to "ok"
    )

    private val numbers = mapOf(
        "0" to "zero", "1" to "one", "2" to "two", "3" to "three", "4" to "four", "5" to "five",
        "6" to "six", "7" to "seven", "8" to "eight", "9" to "nine", "10" to "ten"
    )

    fun tokens(text: String): List<String> {
        val clean = text.lowercase()
            .replace('’', '\'')
            .replace(".", "")
            .replace('-', ' ')
            .replace(Regex("[^a-z0-9' ]"), " ")
        val out = ArrayList<String>()
        for (w in clean.split(' ')) {
            if (w.isBlank()) continue
            val expanded = contractions[w] ?: numbers[w] ?: w.replace("'", "")
            for (t in expanded.split(' ')) if (t.isNotBlank()) out.add(t)
        }
        return out
    }

    /** Palavras da frase como aparecem na tela. */
    fun displayWords(target: String): List<String> = target.split(' ').filter { it.isNotBlank() }

    fun compare(target: String, alternatives: List<String>): Result {
        var best: Result? = null
        for (alt in alternatives) {
            val r = compareOne(target, alt)
            if (best == null || r.score > best.score) best = r
        }
        return best ?: Result(0, BooleanArray(displayWords(target).size), "")
    }

    private fun compareOne(target: String, spoken: String): Result {
        val words = displayWords(target)
        val flat = ArrayList<String>()
        val owner = ArrayList<Int>()
        words.forEachIndexed { i, w -> for (t in tokens(w)) { flat.add(t); owner.add(i) } }
        val said = tokens(spoken)

        // maior subsequência comum
        val n = flat.size
        val m = said.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) for (j in m - 1 downTo 0) {
            dp[i][j] = if (flat[i] == said[j]) dp[i + 1][j + 1] + 1 else maxOf(dp[i + 1][j], dp[i][j + 1])
        }
        val matched = BooleanArray(n)
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                flat[i] == said[j] -> { matched[i] = true; i++; j++ }
                dp[i + 1][j] >= dp[i][j + 1] -> i++
                else -> j++
            }
        }

        val wordOk = BooleanArray(words.size) { true }
        for (k in 0 until n) if (!matched[k]) wordOk[owner[k]] = false
        // palavras sem letras (ex.: "—") contam como certas
        val hits = matched.count { it }
        // penaliza um pouco quem fala palavras demais
        val extra = maxOf(0, m - n)
        val score = if (n == 0) 0 else (100 * hits / (n + extra / 2)).coerceIn(0, 100)
        return Result(score, wordOk, spoken)
    }
}
