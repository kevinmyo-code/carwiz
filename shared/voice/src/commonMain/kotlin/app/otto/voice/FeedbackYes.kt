package app.otto.voice

internal object FeedbackYes {
    private val sendIts = setOf("send it", "yes send it", "yeah send it", "yep send it", "please send it", "yes please send it", "sure send it")

    fun sendsIt(said: String?): Boolean = ConsultPhrases.isPlainYes(said) || said?.let { spokenWords(it).joinToString(" ") } in sendIts
}
