package app.otto.voice

import kotlin.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

class AudioModeSwitch(
    first: AudioMode,
    private val routing: AudioRouting,
    private val mic: Microphone,
    private val voice: TextToSpeech,
    private val out: Speaker,
) {
    private val current = MutableStateFlow(first)
    val mode: StateFlow<AudioMode> = current.asStateFlow()
    private val spoken: Boolean get() = current.value.spoken
    private var ended = false

    @OptIn(ExperimentalCoroutinesApi::class)
    val microphone = Microphone {
        current.map { it.spoken }.distinctUntilChanged().flatMapLatest { on -> if (on) mic.windows() else emptyFlow() }
    }

    val textToSpeech = object : TextToSpeech {
        override suspend fun warmUp() = voice.warmUp()

        override fun speak(sentence: String): Flow<ReplyAudio> = if (spoken) voice.speak(sentence) else emptyFlow()
    }

    val speaker = object : Speaker {
        override val playing: Boolean get() = spoken && out.playing

        override val untilQuiet: Duration get() = if (spoken) out.untilQuiet else Duration.ZERO

        override fun play(clip: Clip) {
            if (spoken) out.play(clip)
        }

        override fun play(audio: ReplyAudio) {
            if (spoken) out.play(audio)
        }

        override fun stop() = out.stop()
    }

    fun begin() {
        if (routing.route(current.value)) return
        routing.route(AudioMode.ChatOnly)
        current.value = AudioMode.ChatOnly
    }

    fun switchTo(mode: AudioMode) {
        if (ended) return
        if (!routing.route(mode)) {
            routing.route(current.value)
            return
        }
        current.value = mode
        if (!mode.spoken) out.stop()
    }

    fun end() {
        ended = true
        routing.release()
    }
}
