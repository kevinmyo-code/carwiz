package app.otto.voice

fun interface SpeechPreconnect {
    suspend fun preconnect(): Preconnect
}

sealed interface Preconnect {
    data object Warmed : Preconnect

    data class Skipped(val reason: String) : Preconnect

    data class Refused(val status: Int) : Preconnect
}
