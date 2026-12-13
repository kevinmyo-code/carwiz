package app.otto.model

sealed interface ExactCar {
    data object Resolved : ExactCar

    data class Ambiguous(val candidates: List<Candidate>) : ExactCar {
        init {
            require(candidates.size >= 2) { "an ambiguous car needs at least two candidates" }
        }
    }

    data object Unknown : ExactCar

    companion object {
        fun of(details: CarDetails, candidates: List<Candidate> = emptyList()): ExactCar = when {
            (details.engine as? Engine.Combustion)?.code != null -> Resolved
            candidates.size >= 2 -> Ambiguous(candidates)
            else -> Unknown
        }
    }
}

data class Candidate(val engine: Engine, val build: Build = Build.None)
