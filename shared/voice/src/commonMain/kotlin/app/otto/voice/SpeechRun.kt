package app.otto.voice

import kotlin.concurrent.Volatile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.takeWhile

class SpeechRun(val tone: Tone) {
    private val written = MutableSharedFlow<String?>(replay = Int.MAX_VALUE)

    @Volatile
    private var ends = emptyList<Int>()
    val sentences: Flow<String> = written.takeWhile { it != null }.filterNotNull()

    fun endOf(sentence: Int): Int = ends.getOrElse(sentence) { ends.last() }

    fun write(sentence: String, end: Int) {
        ends += end
        written.tryEmit(sentence)
    }

    fun close() {
        written.tryEmit(null)
    }
}
