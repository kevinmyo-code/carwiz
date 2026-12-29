package app.otto.voice

internal class HeardThisTurn {
    private val said = mutableListOf<SaidAt>()
    private var heardChars: Int? = null

    fun heard(spokenChars: Int) {
        heardChars = spokenChars
    }

    fun stoppedBefore(from: Int): Boolean = heardChars?.let { it <= from } ?: false

    fun said(index: Int, from: Int) {
        said += SaidAt(index, from)
    }

    fun trimmed(conversation: List<ModelMessage>): List<ModelMessage> {
        val heard = heardOf(conversation)
        return conversation.mapIndexedNotNull { index, message ->
            if (index !in heard) return@mapIndexedNotNull message
            HeardTrim.trimmed(conversation[index], heard.getValue(index))
        }
    }

    fun keepOnlyHeard(conversation: MutableList<ModelMessage>) {
        heardOf(conversation).entries.sortedByDescending { it.key }.forEach { (index, kept) ->
            val message = HeardTrim.trimmed(conversation[index], kept)
            if (message == null) conversation.removeAt(index) else conversation[index] = message
        }
        said.clear()
        heardChars = null
    }

    private fun heardOf(conversation: List<ModelMessage>): Map<Int, String> {
        val chars = heardChars ?: return emptyMap()
        return said.associate { at ->
            val full = HeardTrim.spoken(conversation[at.index])
            at.index to full.take((chars - at.from).coerceIn(0, full.length))
        }
    }

    private class SaidAt(val index: Int, val from: Int)
}
