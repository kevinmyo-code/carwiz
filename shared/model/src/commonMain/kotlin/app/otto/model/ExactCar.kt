package app.otto.model

sealed interface ExactCar {
    data object Resolved : ExactCar

    data object Doubtful : ExactCar

    data class Ambiguous(val candidates: List<Candidate>) : ExactCar {
        init {
            require(candidates.size >= 2) { "an ambiguous car needs at least two candidates" }
        }
    }

    data object Unknown : ExactCar

    companion object {
        fun of(details: CarDetails, candidates: List<Candidate> = emptyList(), warnings: Set<DecodeWarning> = emptySet()): ExactCar = when {
            (details.engine as? Engine.Combustion)?.code == null -> if (candidates.size >= 2) Ambiguous(candidates) else Unknown
            warnings.isEmpty() -> Resolved
            else -> Doubtful
        }
    }
}

data class Candidate(val engine: Engine, val build: Build = Build.None)
