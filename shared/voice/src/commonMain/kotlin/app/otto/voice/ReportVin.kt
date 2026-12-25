package app.otto.voice

internal object ReportVin {
    const val MASK = "[VIN]"
    private const val GAPS = "[\\s\\u00A0]"
    private const val WORD = "[A-Za-z]{4,17}(?![A-Za-z0-9])"
    private const val CHARACTER = "[A-HJ-NPR-Za-hj-npr-z0-9]"
    private const val GAP = "(?:(?:$GAPS+|-)(?!$WORD))?"
    private val whole = Regex("(?<![A-Za-z0-9.])(?=[0-9]*[A-HJ-NPR-Za-hj-npr-z])$CHARACTER{17}(?![A-Za-z0-9])")
    private val split = Regex("(?<![A-Za-z0-9.])(?!$WORD)(?=(?:[0-9](?:$GAPS+|-)?){0,12}[A-Za-z])$CHARACTER(?:$GAP$CHARACTER){12}(?:$GAP[0-9]){4}(?![A-Za-z0-9])")

    fun masked(text: String): String = split.replace(whole.replace(text, MASK), MASK)
}
