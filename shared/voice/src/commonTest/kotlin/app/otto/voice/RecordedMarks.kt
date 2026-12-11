package app.otto.voice

class RecordedMarks : TurnMarks {
    val marks = mutableListOf<TurnMark>()

    override fun mark(mark: TurnMark) {
        marks += mark
    }

    inline fun <reified T : TurnMark> all(): List<T> = marks.filterIsInstance<T>()
}
