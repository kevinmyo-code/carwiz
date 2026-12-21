package app.otto.voice

internal class RecordedCall(val name: String, log: String) {
    private val read = RecordedCallReader().apply { log.lines().filter(String::isNotBlank).map(LogLine::of).forEach(::read) }
    val events: List<Pair<Long, TurnEvent>> = read.events
    val wordsSoFar: List<Pair<Long, String>> = read.wordsSoFar
    val turns: List<RecordedTurn> = read.turns()
    val endsAtMs: Long = read.endsAtMs()
}

internal data class RecordedTurn(
    val tag: Int,
    val startedAtMs: Long,
    val endedAtMs: Long?,
    val heardChars: Int,
    val finalMs: Long,
    val reply: RecordedReply?,
) {
    val words: String get() = if (heardChars == 0) "" else TurnTags.said(tag, heardChars)
}

internal data class RecordedReply(val firstTextAfterAskMs: Long, val doneAfterAskMs: Long, val chars: Int) {
    val sentences: List<Pair<Long, String>>
        get() {
            val count = (chars + SENTENCE_CHARS - 1) / SENTENCE_CHARS
            return List(count) { index ->
                val length = minOf(SENTENCE_CHARS, chars - index * SENTENCE_CHARS)
                val afterAskMs = firstTextAfterAskMs + (doneAfterAskMs - firstTextAfterAskMs) * index / maxOf(1, count - 1)
                afterAskMs to "o".repeat(length - 1) + "."
            }
        }

    private companion object {
        const val SENTENCE_CHARS = 80
    }
}
