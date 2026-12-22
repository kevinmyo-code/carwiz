package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

class FakeWrittenSpeech(private val clock: TestClock, private val tts: FakeTextToSpeech, private val firstAudioMs: Long = 100) : TextToSpeech by tts {
    val written = mutableListOf<List<Pair<Long, SpeechPiece>>>()
    val tones = mutableListOf<Tone>()
    val runs: List<List<String>> get() = written.map { run -> run.map { it.second }.sentences() }
    var cancelled = 0
        private set

    override fun speak(run: Flow<SpeechPiece>, tone: Tone): Flow<SpeechSound> = channelFlow {
        tones += tone
        val got = mutableListOf<Pair<Long, SpeechPiece>>().also { written += it }
        val toSay = Channel<SpeechPiece>(Channel.UNLIMITED)
        launch {
            run.collect { piece ->
                got += clock.nowMs to piece
                toSay.send(piece)
            }
            toSay.close()
        }
        var midSentence = false
        try {
            for (piece in toSay) {
                if (piece == SpeechPiece.SentenceEnd) {
                    send(SpeechSound.SentenceEnd)
                } else if (!midSentence) {
                    delay(firstAudioMs)
                    send(SpeechSound.Audio(ReplyAudio(ShortArray(0))))
                }
                midSentence = piece != SpeechPiece.SentenceEnd
            }
        } catch (e: CancellationException) {
            cancelled++
            throw e
        }
    }
}
