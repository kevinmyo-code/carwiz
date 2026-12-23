package app.otto.ios

import app.otto.garage.SavedGarage
import app.otto.garage.model3d.BuildStop
import app.otto.garage.model3d.Car3dModel
import app.otto.garage.model3d.Car3dState
import app.otto.garage.model3d.CarBuildProgress
import app.otto.garage.model3d.CarSpot
import app.otto.garage.model3d.dueSpots
import app.otto.garage.model3d.triesAgain
import app.otto.garage.partHistory
import app.otto.model.CarId
import app.otto.model.ServiceDue
import app.otto.model.Units
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class PhoneCar3d internal constructor(private val parts: Phone3dParts, private val garage: SavedGarage, private val units: () -> Units, private val scope: CoroutineScope) {
    fun watch(car: String, onChange: (Car3dView) -> Unit): CallWatch {
        val id = CarId(car)
        parts.shelf.load(id)
        return CallWatch(
            scope.launch {
                combine(parts.shelf.states, parts.shelf.progress, garage.garage) { states, progress, saved ->
                    val state = states[id] ?: Car3dState.Loading
                    val due = (state as? Car3dState.Shown)?.let { shown -> saved?.car(id)?.dueSpots(shown.model, Clock.System.now()) }.orEmpty()
                    Triple(state, progress[id], due)
                }.distinctUntilChanged().collect { (state, build, due) -> onChange(car3dView(state, build, due)) }
            },
        )
    }

    fun build(car: String) = parts.shelf.build(CarId(car))

    fun resumeBuilds() = parts.builds.resume()

    fun history(car: String, spot: String): PartHistoryView? {
        val part = CarSpot.of(spot)?.part ?: return null
        val history = garage.garage.value?.car(CarId(car))?.partHistory(part, Clock.System.now()) ?: return null
        return PartHistoryView(
            due = history.due.filterNot { it is ServiceDue.NoHistory }.mapNotNull { dueView(it, units()) },
            noRecord = history.due.filterIsInstance<ServiceDue.NoHistory>().map { it.item.name },
            done = history.done.map { entryView(it, units()) },
        )
    }
}

class PartHistoryView internal constructor(val due: List<ServiceDueView>, val noRecord: List<String>, val done: List<ServiceEntryView>)

class Car3dView internal constructor(val loading: Boolean, val damaged: Boolean, val model: Car3dModelView?, val build: CarBuildView?)

class Car3dModelView internal constructor(private val model: Car3dModel, val due: List<String>) {
    val json: String get() = model.json.toString()
    val bin: String get() = model.bin.toString()

    fun hasSameFiles(other: Car3dModelView): Boolean = model === other.model
}

sealed class CarBuildView

class SendingPhotosView internal constructor(val sent: Int, val of: Int) : CarBuildView()

object BuildingCarView : CarBuildView()

object FetchingCarView : CarBuildView()

class BuildStoppedView internal constructor(val reason: String, val triesAgain: Boolean) : CarBuildView()

private fun car3dView(state: Car3dState, build: CarBuildProgress?, due: Set<CarSpot>) = Car3dView(
    loading = state == Car3dState.Loading,
    damaged = state is Car3dState.Empty && state.damaged,
    model = (state as? Car3dState.Shown)?.model?.let { model -> Car3dModelView(model, due.map { it.id }) },
    build = build?.let(::carBuildView),
)

private fun carBuildView(build: CarBuildProgress): CarBuildView = when (build) {
    is CarBuildProgress.Sending -> SendingPhotosView(build.sent, build.of)
    CarBuildProgress.Building -> BuildingCarView
    CarBuildProgress.Fetching, CarBuildProgress.Done -> FetchingCarView
    is CarBuildProgress.Stopped -> BuildStoppedView(reasonOf(build.why), build.why.triesAgain)
}

private fun reasonOf(stop: BuildStop): String = when (stop) {
    BuildStop.PhotosNotRead -> "PhotosNotRead"
    BuildStop.NotSaved -> "NotSaved"
    is BuildStop.Refused -> stop.why.name
    is BuildStop.Failed -> stop.why.name
}
