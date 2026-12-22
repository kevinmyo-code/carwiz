package app.otto.voice

class SentenceSplitter(private val cutsFirstClause: Boolean = true) {
    private val buffer = StringBuilder()
    private var emitted = 0

    fun feed(delta: String): List<String> {
        buffer.append(delta)
        val out = mutableListOf<String>()
        while (true) {
            val cut = nextCut() ?: break
            val sentence = buffer.substring(0, cut).trim()
            buffer.deleteRange(0, cut)
            if (sentence.isNotEmpty()) {
                out += sentence
                emitted++
            }
        }
        return out
    }

    fun flush(): String? {
        val rest = buffer.toString().trim()
        buffer.clear()
        if (rest.isEmpty()) return null
        emitted++
        return rest
    }

    private fun nextCut(): Int? {
        for (i in buffer.indices) {
            val c = buffer[i]
            if (c == '\n') return i + 1
            if (c !in SENTENCE_ENDS) continue
            var j = i + 1
            while (j < buffer.length && buffer[j] in CLOSERS) j++
            if (j >= buffer.length) return clauseCut()
            if (buffer[j].isWhitespace() && !(c == '.' && isAbbreviation(i))) return j
        }
        return clauseCut()
    }

    private fun clauseCut(): Int? {
        if (!cutsFirstClause || emitted > 0) return null
        var words = 0
        var inWord = false
        for (k in buffer.indices) {
            val c = buffer[k]
            if (c.isWhitespace()) {
                inWord = false
            } else if (!inWord) {
                inWord = true
                words++
            }
            val spaceAfter = k + 1 < buffer.length && buffer[k + 1].isWhitespace()
            if (words >= FIRST_CLAUSE_WORDS && c in CLAUSE_MARKS && spaceAfter) return k + 1
        }
        return null
    }

    private fun isAbbreviation(dot: Int): Boolean {
        var s = dot - 1
        while (s >= 0 && (buffer[s].isLetter() || buffer[s] == '.')) s--
        val word = buffer.substring(s + 1, dot).lowercase()
        if (word.isEmpty()) return false
        if (word.length == 1 && buffer[dot - 1].isUpperCase()) return true
        return word in ABBREVIATIONS
    }

    companion object {
        private const val FIRST_CLAUSE_WORDS = 6
        internal const val CLOSERS = "\"')]”’"
        internal const val SENTENCE_ENDS = ".!?"
        internal const val CLAUSE_MARKS = ",;:–—"
        private val ABBREVIATIONS = setOf(
            "mr", "mrs", "ms", "dr", "st", "jr", "sr", "vs", "etc", "e.g", "i.e", "a.m", "p.m",
            "approx", "u.s", "u.k", "mt", "inc", "ave",
        )
    }
}
