package app.otto.voice

import kotlin.concurrent.Volatile
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow

class SpeechRun(val tone: Tone) {
    private val written = Channel<String>(Channel.UNLIMITED)

    @Volatile
    private var ends = emptyList<Int>()
    val sentences: Flow<String> = written.consumeAsFlow()

    fun endOf(sentence: Int): Int = ends.getOrElse(sentence) { ends.last() }

    fun write(sentence: String, end: Int) {
        ends += end
        written.trySend(sentence)
    }

    fun close() {
        written.close()
    }
}
