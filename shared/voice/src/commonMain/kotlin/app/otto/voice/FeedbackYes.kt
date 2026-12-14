package app.otto.voice

internal object FeedbackYes {
    private val yeses = setOf(
        "send it", "yes send it", "yeah send it", "yep send it", "please send it", "yes please send it", "sure send it",
        "okay", "ok", "yup", "send that", "yes send that", "go ahead", "yeah go ahead", "sounds good",
    )
    private val holdsBack = setOf("but", "dont", "not", "later")

    fun sendsIt(said: String?): Boolean {
        val words = said?.let(::spokenWords) ?: return false
        if (words.any(holdsBack::contains)) return false
        return ConsultPhrases.isPlainYes(said) || words.joinToString(" ") in yeses
    }
}
