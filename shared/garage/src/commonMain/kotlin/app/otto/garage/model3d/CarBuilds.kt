package app.otto.garage.model3d

import app.otto.model.CarId
import kotlin.coroutines.cancellation.CancellationException
import kotlin.io.encoding.Base64
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val ID_BYTES = 16

fun newBuildId(): String = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(Random.nextBytes(ID_BYTES))

class CarBuilds(
    private val server: CarBuildServer,
    private val desk: CarBuildDesk,
    private val files: CarBuildFiles,
    private val scope: CoroutineScope,
    private val newId: () -> String = ::newBuildId,
) {
    private val shown = MutableStateFlow<Map<CarId, CarBuildProgress>>(emptyMap())
    val progress: StateFlow<Map<CarId, CarBuildProgress>> = shown.asStateFlow()
    private val running = mutableMapOf<CarId, Job>()

    fun resume() {
        scope.launch { files.saved().forEach { (car, build) -> run(car) { build } } }
    }

    fun start(car: CarId) = run(car) { files.saved()[car] ?: SavedBuild(newId()).also { files.save(car, it) } }

    fun seen(car: CarId) = shown.update { it - car }

    suspend fun forget(car: CarId) {
        running.remove(car)?.cancelAndJoin()
        shown.update { it - car }
        files.forget(car)
    }

    suspend fun forgetAll() {
        val stopped = running.values.toList()
        running.clear()
        stopped.forEach { it.cancelAndJoin() }
        shown.value = emptyMap()
        files.forgetAll()
    }

    private fun run(car: CarId, from: suspend () -> SavedBuild) {
        if (running[car]?.isActive == true) return
        running[car] = scope.launch {
            val show = { step: CarBuildProgress -> shown.update { it + (car to step) } }
            try {
                CarBuildRun(car, server, desk, files, show).finish(from())
            } catch (stopped: BuildStopped) {
                if (stopped.why.endsTheBuild) files.forget(car)
                show(CarBuildProgress.Stopped(stopped.why))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                show(CarBuildProgress.Stopped(BuildStop.NotSaved))
            }
        }
    }
}

private val BuildStop.endsTheBuild: Boolean
    get() = when (this) {
        is BuildStop.Failed, BuildStop.PhotosNotRead -> true
        is BuildStop.Refused -> why != BuildRefusal.NoAnswer
        BuildStop.NotSaved -> false
    }
