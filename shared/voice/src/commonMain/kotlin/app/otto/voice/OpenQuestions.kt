package app.otto.voice

internal class OpenQuestions<T> {
    private data class Asked<T>(val change: T, val turn: Int)

    private var asked = emptySet<Asked<T>>()

    fun from(turn: Int): List<T> = asked.filter { it.turn == turn }.map { it.change }

    fun agreed(change: T, turn: Int, yes: Boolean): Boolean {
        val question = Asked(change, turn - 1)
        val agreed = yes && question in asked
        asked = asked.filter { it.turn >= turn - 1 }.toSet() - question
        if (!agreed) asked = asked + Asked(change, turn)
        return agreed
    }

    fun voided(): Set<T> = asked.map { it.change }.toSet().also { asked = emptySet() }
}
