package app.otto.voice

internal class LookUpQuestion(said: String, onAGuestCar: Boolean) {
    private val sentence = SaidSentence(said)
    private val words = UserCues.wordsOf(said)
    private val isAboutACarNotOnTheCall = !onAGuestCar && says(LookUpWords.OTHER_CAR) && !says(LookUpWords.THIS_ONE)

    val isSetAside = isAboutACarNotOnTheCall || says(LookUpWords.DECLINED) || says(LookUpWords.DEFINITION)
    val wantsToKnow = sentence.asks || sentence.asksForAnAction || says(LookUpWords.REQUEST)
    val isLost = says(LookUpWords.LOST)
    val tellsOfALeak = !says(LookUpWords.NO_LEAK) && !says(LookUpWords.NOT_THE_CAR)

    fun says(phrases: Regex): Boolean = phrases.containsMatchIn(words)
}
