package app.otto.sims

interface Owner {
    val waitsForLookups: Boolean

    suspend fun next(ottoSaid: String?): SimTurn?
}

class FixedTurns(turns: List<SimTurn>) : Owner {
    private val left = ArrayDeque(turns)

    override val waitsForLookups = false

    override suspend fun next(ottoSaid: String?): SimTurn? = left.removeFirstOrNull()
}
