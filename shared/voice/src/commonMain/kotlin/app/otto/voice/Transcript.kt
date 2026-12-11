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
    private var userSaying: Int? = null

    fun ottoSaid(text: String) {
        add(TranscriptLine(Who.Otto, text))
    }

    fun userSaying(text: String) {
        val line = userSaying
        if (line == null) userSaying = add(TranscriptLine(Who.User, text)) else replace(line, text)
    }

    fun userSaid(text: String) {
        val line = userSaying
        userSaying = null
        if (line == null) add(TranscriptLine(Who.User, text)) else replace(line, text)
    }

    fun userSent(turn: ModelMessage.FromUser) {
        when (turn) {
            is ModelMessage.UserSaid -> userSaid(turn.text)
            is ModelMessage.UserShowed -> add(TranscriptLine(Who.User, "", turn.photo))
        }
    }

    suspend fun userFinished(finalText: suspend () -> String): String {
        val text = try {
            finalText()
        } catch (e: Exception) {
            userSaying?.let(::remove)
            userSaying = null
            throw e
        }
        userSaid(text)
        return text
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

    private fun remove(at: Int) = all.update { lines -> lines.filterIndexed { index, _ -> index != at } }

    private fun extend(at: Int, delta: String) = edit(at) { it + delta }

    private fun replace(at: Int, text: String) = edit(at) { text }

    private fun edit(at: Int, change: (String) -> String) = all.update { lines ->
        lines.mapIndexed { index, line -> if (index == at) line.copy(text = change(line.text)) else line }
    }
}
