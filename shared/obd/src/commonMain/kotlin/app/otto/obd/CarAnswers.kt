package app.otto.obd

private const val SEGMENT_INDICES = 16
private const val MOST_WAYS_TO_JOIN = 64
private val LENGTH_LINE = Regex("[0-9A-F]{3}")
private val SEGMENT_LINE = Regex("([0-9A-F]):((?:[0-9A-F]{2})*)")
private val DATA_LINE = Regex("(?:[0-9A-F]{2})+")

internal data class CarAnswers(val messages: List<List<Int>>, val whole: Boolean)

internal fun answersIn(lines: List<String>): CarAnswers {
    val ways = lines.map(::replyLine).fold(listOf(JoinedLines())) { ways, line -> ways.flatMap { it.with(line) }.take(MOST_WAYS_TO_JOIN) }
    val best = ways.maxWith(compareBy(JoinedLines::whole, JoinedLines::fillerFits))
    return CarAnswers(best.messages.filter(Message::whole).map { it.bytes.take(it.length) }, best.whole)
}

private sealed interface ReplyLine {
    data class Whole(val bytes: List<Int>) : ReplyLine
    data class Length(val bytes: Int) : ReplyLine
    data class Segment(val index: Int, val bytes: List<Int>) : ReplyLine
    data object Unreadable : ReplyLine
}

private fun replyLine(text: String): ReplyLine {
    val line = compact(text)
    val segment = SEGMENT_LINE.matchEntire(line)
    return when {
        LENGTH_LINE.matches(line) -> ReplyLine.Length(line.toInt(16))
        segment != null -> ReplyLine.Segment(segment.groupValues[1].toInt(16), hexBytes(segment.groupValues[2]))
        DATA_LINE.matches(line) -> ReplyLine.Whole(hexBytes(line))
        else -> ReplyLine.Unreadable
    }
}

private class Message(val length: Int, val bytes: List<Int> = emptyList(), private val nextIndex: Int = 0) {
    val whole = bytes.size >= length
    val fillerFits = bytes.drop(length).distinct().size <= 1

    fun awaits(segment: ReplyLine.Segment): Boolean = !whole && segment.index == nextIndex

    operator fun plus(segment: ReplyLine.Segment) = Message(length, bytes + segment.bytes, (segment.index + 1) % SEGMENT_INDICES)
}

private class JoinedLines(val messages: List<Message> = emptyList(), private val everyLineFits: Boolean = true) {
    val whole = everyLineFits && messages.all(Message::whole)
    val fillerFits = messages.all(Message::fillerFits)

    fun with(line: ReplyLine): List<JoinedLines> = when (line) {
        is ReplyLine.Whole -> listOf(JoinedLines(messages + Message(line.bytes.size, line.bytes), everyLineFits))
        is ReplyLine.Length -> listOf(JoinedLines(messages + Message(line.bytes), everyLineFits))
        is ReplyLine.Segment -> messages.filter { it.awaits(line) }
            .map { owner -> JoinedLines(messages.map { if (it === owner) it + line else it }, everyLineFits) }
            .ifEmpty { listOf(JoinedLines(messages, everyLineFits = false)) }
        ReplyLine.Unreadable -> listOf(JoinedLines(messages, everyLineFits = false))
    }
}

private fun hexBytes(hex: String): List<Int> = hex.chunked(2).map { it.toInt(16) }
