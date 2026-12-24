package app.otto.voice

internal object WordRules {
    const val A_PLAIN_FACT = "The car is blue."

    fun build() {
        AckChoice.of(A_PLAIN_FACT)
        HardCaseClue.heardIn(A_PLAIN_FACT)
        AskedLookUp.due(cue = null, A_PLAIN_FACT, before = emptyList(), CarSnapshot.NoCar, AdapterSeen.Never)
    }
}
