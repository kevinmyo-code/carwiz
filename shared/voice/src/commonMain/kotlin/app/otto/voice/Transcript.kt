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
    val nextLine: Int get() = all.value.size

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
            is ModelMessage.AppNoticed -> Unit
        }
    }

    fun ottoSaying(reply: Flow<ReplyText>): Flow<ReplyText> = flow {
        var index: Int? = null
        reply.collect { delta ->
            val line = index
            if (line == null) index = add(TranscriptLine(Who.Otto, delta.words, at = callTime())) else extend(line, delta.words)
            emit(delta)
        }
    }

    fun ottoJustSaid(text: String): Boolean {
        val his = all.value.lastOrNull { it.who == Who.Otto }?.let { spokenWords(it.text).toSet() } ?: return false
        val heard = spokenWords(text)
        return heard.count { it in his } * 2 > heard.size
    }

    fun ottoCut(fromLine: Int, spokenChars: Int) {
        val kept = spokenPart(all.value, fromLine, spokenChars)
        all.value = kept.filterNotNull()
        userSaying = userSaying?.let { line -> line - kept.take(line).count { it == null } }
    }

    private fun spokenPart(lines: List<TranscriptLine>, fromLine: Int, spokenChars: Int): List<TranscriptLine?> {
        var left = spokenChars
        return lines.mapIndexed { index, line ->
            if (index < fromLine || line.who != Who.Otto) return@mapIndexed line
            val spoken = line.text.take(left)
            left -= spoken.length
            line.copy(text = spoken).takeIf { spoken.isNotEmpty() }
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
