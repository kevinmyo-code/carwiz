package app.otto.voice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow

class FakeTextToSpeech(
    private val clock: TestClock,
    private val warmUpMs: Long = 600,
    private val firstAudioMs: List<Long> = listOf(250),
    private val laterAudioMs: List<Long> = emptyList(),
    private val refusal: Exception? = null,
    private val silent: Set<String> = emptySet(),
) : TextToSpeech {
    val said = mutableListOf<Pair<String, Tone>>()
    val spoken: List<String> get() = said.map { it.first }
    val warmUpsAtMs = mutableListOf<Long>()
    var readyAtMs: Long? = null
        private set
    var closed = false
        private set

    override fun close() {
        closed = true
    }

    override suspend fun warmUp() {
        warmUpsAtMs += clock.nowMs
        delay(warmUpMs)
        readyAtMs = clock.nowMs
    }

    override fun speak(run: Flow<SpeechPiece>, tone: Tone): Flow<SpeechSound> = flow {
        val sentence = StringBuilder()
        var heardIn = tone
        run.collect { piece ->
            when (piece) {
                is SpeechPiece.Words -> sentence.append(piece.text)
                SpeechPiece.SentenceEnd -> {
                    say(sentence.toString().trim(), heardIn)
                    heardIn = tone.afterOpening
                    emit(SpeechSound.SentenceEnd)
                    sentence.clear()
                }
            }
        }
    }

    private suspend fun FlowCollector<SpeechSound>.say(sentence: String, tone: Tone) {
        val waitMs = firstAudioMs[spoken.size % firstAudioMs.size]
        said += sentence to tone
        delay(waitMs)
        refusal?.let { throw it }
        if (sentence in silent) return
        emit(SpeechSound.Audio(ReplyAudio(ShortArray(0))))
        laterAudioMs.forEach {
            delay(it)
            emit(SpeechSound.Audio(ReplyAudio(ShortArray(0))))
        }
    }
}
