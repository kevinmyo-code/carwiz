package app.otto.voice

internal object SaidClauses {
    private const val BAR = " | "
    const val END = "(?= \\||$)"
    private val A_PAUSE = Regex("[,;:.!?\u2026\u2013\u2014]+(\\s+|$)")
    private val JOINED_ON = Regex(" (?=(but|and|so|because|cause|then|or) )")

    fun of(said: String): String =
        said.split(A_PAUSE).map(UserCues::wordsOf).filter { it.isNotEmpty() }.joinToString(BAR).replace(JOINED_ON, BAR)
}
