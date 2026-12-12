package app.otto.voice

sealed interface SpeechToTextStep {
    data object EndSent : SpeechToTextStep

    data class Interim(val n: Int) : SpeechToTextStep

    data class FinalPiece(val chars: Int) : SpeechToTextStep

    data class Final(val chars: Int) : SpeechToTextStep
}
