package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.car3d.Car3dModel
import app.otto.garage.model3d.CarBuildProgress
import app.otto.garage.model3d.CarBuilds
import app.otto.model.CarId
import app.otto.storage.Car3dFile
import app.otto.storage.Car3dFolder
import app.otto.storage.Car3dRefusal
import java.io.InputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface Car3dState {
    data object Loading : Car3dState

    data object Copying : Car3dState

    data class Empty(val trouble: Car3dTrouble?) : Car3dState

    data class Shown(val model: Car3dModel, val trouble: Car3dTrouble?) : Car3dState
}

class Car3dViewModel(private val folder: Car3dFolder, private val builds: CarBuilds) : ViewModel() {
    val progress: StateFlow<Map<CarId, CarBuildProgress>> get() = builds.progress
    private val cars = MutableStateFlow<Map<CarId, Car3dState>>(emptyMap())
    val states: StateFlow<Map<CarId, Car3dState>> = cars.asStateFlow()

    init {
        viewModelScope.launch {
            builds.progress.collect { all ->
                for (car in all.filterValues { it == CarBuildProgress.Done }.keys) {
                    showKept(car, trouble = null)
                    builds.seen(car)
                }
            }
        }
    }

    fun build(car: CarId) = builds.start(car)

    fun load(car: CarId) {
        if (car in cars.value) return
        show(car, Car3dState.Loading)
        viewModelScope.launch { showKept(car, trouble = null) }
    }

    fun choose(car: CarId, open: () -> InputStream?) {
        show(car, Car3dState.Copying)
        viewModelScope.launch {
            val refused = folder.import(car, open) as? Car3dFile.Refused
            showKept(car, refused?.why?.trouble)
        }
    }

    fun noFilesApp(car: CarId) {
        viewModelScope.launch { showKept(car, Car3dTrouble.NoFilesApp) }
    }

    private suspend fun showKept(car: CarId, trouble: Car3dTrouble?) = show(
        car,
        when (val file = folder.read(car)) {
            Car3dFile.None -> Car3dState.Empty(trouble)
            is Car3dFile.Refused -> Car3dState.Empty(trouble ?: file.why.trouble)
            is Car3dFile.Kept -> Car3dState.Shown(file.model, trouble)
        },
    )

    private fun show(car: CarId, state: Car3dState) = cars.update { it + (car to state) }
}

private val Car3dRefusal.trouble: Car3dTrouble
    get() = when (this) {
        Car3dRefusal.NotA3dCar -> Car3dTrouble.NotA3dCar
        Car3dRefusal.TooBig -> Car3dTrouble.TooBig
        Car3dRefusal.Damaged -> Car3dTrouble.Damaged
        Car3dRefusal.NotCopied -> Car3dTrouble.NotCopied
    }
