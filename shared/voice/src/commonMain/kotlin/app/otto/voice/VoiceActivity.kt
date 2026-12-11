package app.otto.voice

fun interface VoiceActivity {
    fun speechProbability(window: AudioWindow): Float
}
