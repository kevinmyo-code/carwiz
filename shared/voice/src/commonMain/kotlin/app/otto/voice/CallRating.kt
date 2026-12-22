package app.otto.voice

sealed interface CallRating {
    sealed interface Told : CallRating

    data object Good : Told

    data object Skipped : CallRating

    data class Bad(val why: BadCallWhy) : Told
}

enum class BadCallWhy { NotAsked, NotSaid, Misheard, WrongDiagnosis, TooSlow, SomethingElse }

private val everyRating: List<CallRating> = listOf(CallRating.Good, CallRating.Skipped) + BadCallWhy.entries.map(CallRating::Bad)

internal val CallRating.saved: String
    get() = when (this) {
        CallRating.Good -> "Good"
        CallRating.Skipped -> "Skipped"
        is CallRating.Bad -> "Bad.${why.name}"
    }

internal fun savedRating(saved: String): CallRating? = everyRating.firstOrNull { it.saved == saved }
