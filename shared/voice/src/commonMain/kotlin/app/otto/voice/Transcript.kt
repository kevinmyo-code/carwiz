package app.otto.voice

import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update

class Transcript(private val callTime: () -> Duration) {
    private val all = MutableStateFlow(emptyList<TranscriptLine>())
    val lines: StateFlow<List<TranscriptLine>> = all.asStateFlow()
    private var userSaying: Int? = null

    fun ottoSaid(text: String) {
        add(TranscriptLine(Who.Otto, text, at = callTime()))
    }

    fun userSaying(text: String) {
        val line = userSaying
        if (line != null) replace(line, text) else if (text.isNotBlank()) userSaying = add(TranscriptLine(Who.User, text, at = callTime()))
    }

    fun userDone() {
        userSaying = null
    }

    fun userNotHeard() {
        userSaying?.let(::remove)
        userSaying = null
    }

    fun userSent(turn: ModelMessage.FromUser) {
        when (turn) {
            is ModelMessage.UserSaid -> add(TranscriptLine(Who.User, turn.text, at = callTime()))
            is ModelMessage.UserShowed -> add(TranscriptLine(Who.User, "", turn.photo, callTime()))
        }
    }

    fun ottoSaying(reply: Flow<String>): Flow<String> = flow {
        var index: Int? = null
        reply.collect { delta ->
            val line = index
            if (line == null) index = add(TranscriptLine(Who.Otto, delta, at = callTime())) else extend(line, delta)
            emit(delta)
        }
    }

    private fun add(line: TranscriptLine): Int {
        var index = 0
        all.update { lines ->
            index = lines.size
            lines + line
        }
        return index
    }

    private fun remove(index: Int) = all.update { lines -> lines.filterIndexed { position, _ -> position != index } }

    private fun extend(index: Int, delta: String) = edit(index) { it + delta }

    private fun replace(index: Int, text: String) = edit(index) { text }

    private fun edit(index: Int, change: (String) -> String) = all.update { lines ->
        lines.mapIndexed { position, line -> if (position == index) line.copy(text = change(line.text)) else line }
    }
}
