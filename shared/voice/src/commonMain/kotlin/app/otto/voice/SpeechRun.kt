package app.otto.voice

import kotlin.concurrent.Volatile
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow

class SpeechRun(val tone: Tone) {
    private val written = Channel<SpeechPiece>(Channel.UNLIMITED)

    @Volatile
    private var sentenceEnds = emptyList<Int>()
    private var midSentence = false
    val pieces: Flow<SpeechPiece> = written.consumeAsFlow()
    val started: Boolean get() = sentenceEnds.isNotEmpty()

    fun endOf(sentence: Int): Int = sentenceEnds.getOrElse(sentence) { sentenceEnds.last() }

    fun write(words: String, end: Int) {
        val opensLaterSentence = started && !midSentence
        sentenceEnds = (if (midSentence) sentenceEnds.dropLast(1) else sentenceEnds) + end
        midSentence = true
        written.trySend(SpeechPiece.Words(if (opensLaterSentence) " $words" else words))
    }

    fun endSentence() {
        if (!midSentence) return
        midSentence = false
        written.trySend(SpeechPiece.SentenceEnd)
    }

    fun close() {
        endSentence()
        written.close()
    }
}
