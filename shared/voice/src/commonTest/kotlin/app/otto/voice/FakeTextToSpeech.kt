package app.otto.voice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FakeTextToSpeech(
    private val clock: TestClock,
    private val warmUpMs: Long = 600,
    private val firstAudioMs: List<Long> = listOf(250),
    private val laterAudioMs: List<Long> = emptyList(),
    private val refusal: Exception? = null,
    private val silent: Set<String> = emptySet(),
) : TextToSpeech {
    val spoken = mutableListOf<String>()
    val warmUpsAtMs = mutableListOf<Long>()
    var readyAtMs: Long? = null
        private set

    override suspend fun warmUp() {
        warmUpsAtMs += clock.nowMs
        delay(warmUpMs)
        readyAtMs = clock.nowMs
    }

    override fun speak(sentence: String): Flow<ReplyAudio> = flow {
        val waitMs = firstAudioMs[spoken.size % firstAudioMs.size]
        spoken += sentence
        delay(waitMs)
        refusal?.let { throw it }
        if (sentence in silent) return@flow
        emit(ReplyAudio(ShortArray(0)))
        laterAudioMs.forEach {
            delay(it)
            emit(ReplyAudio(ShortArray(0)))
        }
    }
}
