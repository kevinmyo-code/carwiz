package app.otto.voice

import kotlin.concurrent.Volatile

class RecentTurnMarks : TurnMarks {
    @Volatile private var turns: List<List<String>> = listOf(emptyList())
    private val lines = TurnMarkLog(::keep)

    override fun mark(mark: TurnMark) {
        if (mark is TurnMark.TurnStart || mark == TurnMark.TypedTurn) turns = (turns + listOf(emptyList<String>())).takeLast(TURNS)
        lines.mark(mark)
    }

    fun lastTurns(): List<List<String>> = turns.filter { it.isNotEmpty() }

    private fun keep(line: String) {
        val turn = turns.last()
        if (turn.size < MARKS_PER_TURN) turns = turns.dropLast(1) + listOf(turn + line.take(MARK_CHARS))
    }

    companion object {
        const val TURNS = 5
        const val MARKS_PER_TURN = 100
        const val MARK_CHARS = 300
    }
}
