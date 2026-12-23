package app.otto.garage.model3d

data class BuildFile(val name: String, val path: String)

const val FEWEST_WALK_PHOTOS = 20

class WalkFiles(val record: BuildFile, val photos: List<BuildFile>)

enum class SendAnswer { Kept, PassExpired, AlreadyStarted, Refused, NoAnswer }

sealed interface StartAnswer {
    data object Started : StartAnswer

    data class Missing(val names: Set<String>) : StartAnswer

    data object PassExpired : StartAnswer

    data object Refused : StartAnswer

    data object NoAnswer : StartAnswer
}

enum class FetchAnswer { Fetched, Gone, NoAnswer }

interface CarBuildDesk {
    suspend fun send(to: BuildPass, file: BuildFile): SendAnswer

    suspend fun start(build: BuildPass): StartAnswer

    suspend fun fetch(from: BuildPass, into: String): FetchAnswer

    suspend fun delete(car: BuildPass)
}
