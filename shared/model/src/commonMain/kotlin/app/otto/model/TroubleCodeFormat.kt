package app.otto.model

object TroubleCodeFormat {
    private val format = Regex("[PCBU][0-3][0-9A-F]{3}")

    fun matches(text: String): Boolean = format.matches(text)
}
