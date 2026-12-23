package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach

class FakeWrittenSpeech(private val clock: TestClock, private val tts: FakeTextToSpeech, private val firstAudioMs: Long = 100) : TextToSpeech by tts {
    val written = mutableListOf<List<Pair<Long, String>>>()
    val tones = mutableListOf<Tone>()
    val runs: List<List<String>> get() = written.map { run -> run.map { it.second } }
    var cancelled = 0
        private set

    override fun speak(sentences: Flow<String>, tone: Tone): Flow<SpeechSound> = flow {
        tones += tone
        val got = mutableListOf<Pair<Long, String>>().also { written += it }
        try {
            sentences.onEach { got += clock.nowMs to it }.buffer(Channel.UNLIMITED).collect {
                delay(firstAudioMs)
                emit(SpeechSound.Audio(ReplyAudio(ShortArray(0))))
                emit(SpeechSound.SentenceEnd)
            }
        } catch (e: CancellationException) {
            cancelled++
            throw e
        }
    }
}
