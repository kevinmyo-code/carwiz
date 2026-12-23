package app.otto.garage.model3d

import app.otto.model.CarId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

internal class BuildStopped(val why: BuildStop) : Exception()

internal class CarBuildRun(
    private val car: CarId,
    private val server: CarBuildServer,
    private val desk: CarBuildDesk,
    private val files: CarBuildFiles,
    private val show: (CarBuildProgress) -> Unit,
) {
    suspend fun finish(from: SavedBuild) {
        if (!from.started) upload(from)
        show(CarBuildProgress.Building)
        val ready = whenReady(from.id)
        show(CarBuildProgress.Fetching)
        val fetched = bringHome(from.id, ready)
        files.forget(car)
        desk.delete(fetched)
        show(CarBuildProgress.Done)
    }

    private suspend fun upload(from: SavedBuild) {
        val walk = files.walk(car) ?: throw BuildStopped(BuildStop.PhotosNotRead)
        var build = from
        repeat(ROUNDS) {
            val pass = passFor(build.id, walk.photos.size) ?: return
            build = sendAll(build, walk, pass) ?: return@repeat
            when (val answer = desk.start(pass)) {
                StartAnswer.Started -> return files.save(car, build.copy(started = true))
                is StartAnswer.Missing -> {
                    build = build.copy(sent = build.sent - answer.names)
                    files.save(car, build)
                }
                StartAnswer.PassExpired -> Unit
                StartAnswer.Refused -> throw BuildStopped(BuildStop.Failed(BuildFailure.PhotosUnreadable))
                StartAnswer.NoAnswer -> throw noAnswer()
            }
        }
        throw noAnswer()
    }

    private suspend fun passFor(build: String, photos: Int): BuildPass? = when (val answer = server.ask(build, photos)) {
        is BuildAnswer.Done -> answer.value
        is BuildAnswer.Refused -> if (answer.why == BuildRefusal.Over) null else throw BuildStopped(BuildStop.Refused(answer.why))
    }

    private suspend fun sendAll(from: SavedBuild, walk: WalkFiles, pass: BuildPass): SavedBuild? {
        var build = from
        for (file in walk.photos.filterNot { it.name in from.sent } + walk.record) {
            show(CarBuildProgress.Sending(walk.photos.count { it.name in build.sent }, walk.photos.size))
            when (sent(pass, file)) {
                SendAnswer.Kept -> if (file != walk.record) build = build.copy(sent = build.sent + file.name).also { files.save(car, it) }
                SendAnswer.AlreadyStarted -> return build
                SendAnswer.PassExpired -> return null
                SendAnswer.Refused -> throw BuildStopped(BuildStop.Failed(BuildFailure.PhotosUnreadable))
                SendAnswer.NoAnswer -> throw noAnswer()
            }
        }
        return build
    }

    private suspend fun sent(pass: BuildPass, file: BuildFile): SendAnswer {
        for (pause in betweenTries) {
            val answer = desk.send(pass, file)
            if (answer != SendAnswer.NoAnswer) return answer
            delay(pause)
        }
        return desk.send(pass, file)
    }

    private suspend fun whenReady(build: String): BuildPass {
        var pause: Duration = FIRST_LOOK
        while (true) {
            when (val answer = server.state(build)) {
                is BuildAnswer.Done -> when (val state = answer.value) {
                    BuildState.Working -> Unit
                    is BuildState.Ready -> return state.car
                    is BuildState.Failed -> throw BuildStopped(BuildStop.Failed(state.why))
                }
                is BuildAnswer.Refused -> if (answer.why != BuildRefusal.NoAnswer) throw BuildStopped(BuildStop.Refused(answer.why))
            }
            delay(pause)
            pause = minOf(pause * 2, LONGEST_LOOK)
        }
    }

    private suspend fun bringHome(build: String, first: BuildPass): BuildPass {
        var pass = first
        for (pause in betweenTries) {
            when (files.keep(car) { desk.fetch(pass, it) }) {
                KeptCar.Kept -> return pass
                KeptCar.Gone -> throw BuildStopped(BuildStop.Refused(BuildRefusal.Gone))
                KeptCar.NotSaved -> throw BuildStopped(BuildStop.NotSaved)
                KeptCar.NotFetched -> {
                    delay(pause)
                    pass = whenReady(build)
                }
            }
        }
        throw noAnswer()
    }

    private fun noAnswer() = BuildStopped(BuildStop.Refused(BuildRefusal.NoAnswer))

    private companion object {
        const val ROUNDS = 3
        val betweenTries = listOf(2.seconds, 5.seconds, 15.seconds)
        val FIRST_LOOK = 15.seconds
        val LONGEST_LOOK = 2.minutes
    }
}
