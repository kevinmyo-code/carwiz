package app.otto.voice

sealed interface Ring {
    data class Recorded(val clip: Clip) : Ring

    data object Tone : Ring
}
