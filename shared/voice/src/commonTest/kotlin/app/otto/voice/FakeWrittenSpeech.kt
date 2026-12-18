package app.otto.voice

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

class FakeWrittenSpeech(private val clock: TestClock, private val tts: FakeTextToSpeech, private val firstAudioMs: Long = 100) : TextToSpeech by tts {
    val written = mutableListOf<List<Pair<Long, String>>>()

    override val writing = WrittenSpeech { pieces, _ ->
        channelFlow {
            val got = mutableListOf<Pair<Long, String>>().also { written += it }
            val firstPiece = CompletableDeferred<Unit>()
            val reading = launch {
                pieces.collect { piece ->
                    got += clock.nowMs to piece
                    firstPiece.complete(Unit)
                }
            }
            firstPiece.await()
            delay(firstAudioMs)
            send(ReplyAudio(ShortArray(0)))
            reading.join()
        }
    }
}
