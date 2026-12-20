package app.otto.voice

class CountedAlerts : AlertLedger {
    private val tallies = ArrayDeque<AlertTally>()
    val turns = mutableListOf<String>()
    var failure: Exception? = null

    fun answer(tally: AlertTally) = tallies.addLast(tally)

    override suspend fun counted(turn: String): AlertTally {
        turns += turn
        failure?.let { throw it }
        return tallies.removeFirstOrNull() ?: AlertTally.Counted(turns.size, LIMIT)
    }

    private companion object {
        const val LIMIT = 30
    }
}
