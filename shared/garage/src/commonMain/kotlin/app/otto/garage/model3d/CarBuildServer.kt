package app.otto.garage.model3d

class BuildPass(val url: String, val pass: String)

enum class BuildRefusal { AppCheck, OneAtATime, DailyLimit, EveryoneLimit, NotSetUp, Over, Gone, NoAnswer }

enum class BuildFailure { PhotosUnreadable, TooFewPhotosPlaced, NoCarFound, CarNotSeparated, FrontNotKnown, BuilderBroke }

sealed interface BuildAnswer<out T> {
    data class Done<T>(val value: T) : BuildAnswer<T>

    data class Refused(val why: BuildRefusal) : BuildAnswer<Nothing>
}

sealed interface BuildState {
    data object Working : BuildState

    class Ready(val car: BuildPass) : BuildState

    data class Failed(val why: BuildFailure) : BuildState
}

interface CarBuildServer {
    suspend fun ask(build: String, photos: Int): BuildAnswer<BuildPass>

    suspend fun state(build: String): BuildAnswer<BuildState>

    suspend fun giveUp(build: String): Boolean
}
