package app.otto.garage.model3d

import app.otto.model.CarId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface Car3dState {
    data object Loading : Car3dState

    data class Empty(val damaged: Boolean) : Car3dState

    data class Shown(val model: Car3dModel) : Car3dState
}

class Car3dShelf(private val folder: Car3dFolder, private val builds: CarBuilds, private val scope: CoroutineScope) {
    val progress: StateFlow<Map<CarId, CarBuildProgress>> get() = builds.progress
    private val cars = MutableStateFlow<Map<CarId, Car3dState>>(emptyMap())
    val states: StateFlow<Map<CarId, Car3dState>> = cars.asStateFlow()

    init {
        scope.launch {
            builds.progress.collect { all ->
                for (car in all.filterValues { it == CarBuildProgress.Done }.keys) {
                    showKept(car)
                    builds.seen(car)
                }
            }
        }
    }

    fun build(car: CarId) = builds.start(car)

    fun load(car: CarId) {
        if (car in cars.value) return
        show(car, Car3dState.Loading)
        scope.launch { showKept(car) }
    }

    private suspend fun showKept(car: CarId) = show(
        car,
        when (val file = folder.read(car)) {
            Car3dFile.None -> Car3dState.Empty(damaged = false)
            is Car3dFile.Refused -> Car3dState.Empty(damaged = true)
            is Car3dFile.Kept -> Car3dState.Shown(file.model)
        },
    )

    private fun show(car: CarId, state: Car3dState) = cars.update { it + (car to state) }
}
