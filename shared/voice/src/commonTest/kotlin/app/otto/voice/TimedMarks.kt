package app.otto.voice

internal class TimedMarks(private val clock: TestClock) : TurnMarks {
    val marks = mutableListOf<Pair<Long, TurnMark>>()

    override fun mark(mark: TurnMark) {
        marks += clock.nowMs to mark
    }
}
