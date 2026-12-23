package app.otto.voice

enum class WordsMissing(override val wire: String) : WhyLetGo {
    NoWords("no_words"),
    TimedOut("timed_out"),
    Failed("failed"),
    ;

    companion object {
        fun of(trouble: VendorTrouble): WordsMissing = when (trouble) {
            is NoWordsHeard -> NoWords
            is NothingHeard -> of(trouble.missed)
            is VendorTimeout -> TimedOut
            is VendorFailure -> Failed
        }
    }
}
