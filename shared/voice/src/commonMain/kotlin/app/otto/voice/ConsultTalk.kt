package app.otto.voice

internal object ConsultTalk {
    const val MOST_CHARS_IN_A_LINE = 1_800
    private val whole = Room(lines = 70, chars = 14_500)
    private val opening = Room(lines = 12, chars = 6_000)
    private val newest = Room(lines = 58, chars = 8_500)

    fun of(conversation: List<ModelMessage>): List<TalkLine> {
        val all = conversation.mapNotNull(::lineOf).flatMap(::inPieces)
        if (whole.fill(all).size == all.size) return all
        val first = opening.fill(all)
        return first + newest.fill(all.drop(first.size).asReversed()).asReversed()
    }

    private fun lineOf(message: ModelMessage): TalkLine? {
        val line = when (message) {
            is ModelMessage.UserSaid -> TalkLine(TalkLine.Who.Owner, message.text).takeIf { message.text != OttoBrief.PHOTO_SHOWN_EARLIER }
            else -> UserCues.ottoWords(message)?.let { TalkLine(TalkLine.Who.Otto, it) }
        }
        return line?.copy(said = VinShapes.without(line.said).trim())?.takeIf { it.said.isNotEmpty() }
    }

    private fun inPieces(line: TalkLine): List<TalkLine> = buildList {
        var rest = line.said
        while (rest.length > MOST_CHARS_IN_A_LINE) {
            val cut = rest.lastIndexOf(' ', MOST_CHARS_IN_A_LINE).takeIf { it > 0 } ?: MOST_CHARS_IN_A_LINE
            add(line.copy(said = rest.take(cut)))
            rest = rest.drop(cut).trimStart()
        }
        if (rest.isNotEmpty()) add(line.copy(said = rest))
    }

    private class Room(private val lines: Int, private val chars: Int) {
        fun fill(from: List<TalkLine>): List<TalkLine> {
            var left = chars
            return from.take(lines).takeWhile { line ->
                left -= line.said.length
                left >= 0
            }
        }
    }
}
