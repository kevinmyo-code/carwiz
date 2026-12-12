package app.otto.voice

fun interface VoiceActivity {
    suspend fun speechProbability(window: AudioWindow): Float
}
