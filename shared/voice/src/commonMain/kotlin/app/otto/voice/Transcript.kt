package app.otto.voice

import app.otto.voice.TranscriptLine.Who
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update

class Transcript {
    private val all = MutableStateFlow(emptyList<TranscriptLine>())
    val lines: StateFlow<List<TranscriptLine>> = all.asStateFlow()

    fun ottoSaid(text: String) {
        add(TranscriptLine(Who.Otto, text))
    }

    fun userSaid(text: String) {
        add(TranscriptLine(Who.User, text))
    }

    fun ottoSaying(reply: Flow<String>): Flow<String> = flow {
        var at: Int? = null
        reply.collect { delta ->
            val line = at
            if (line == null) at = add(TranscriptLine(Who.Otto, delta)) else extend(line, delta)
            emit(delta)
        }
    }

    private fun add(line: TranscriptLine): Int {
        var at = 0
        all.update { lines ->
            at = lines.size
            lines + line
        }
        return at
    }

    private fun extend(at: Int, delta: String) = all.update { lines ->
        lines.mapIndexed { index, line -> if (index == at) line.copy(text = line.text + delta) else line }
    }
}
