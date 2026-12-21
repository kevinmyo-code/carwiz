package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GarageActions(
    private val scope: CoroutineScope,
    private val saved: SavedGarage,
    private val watch: CarWatch,
    private val drives: DriveBook,
    private val forgetNotes: suspend (CarId) -> Boolean,
    private val log: DebugLog = DebugLog.Off,
) {
    private val scanning = watch.scanning
    private var scanWork: Job? = null
    private val keptNotes = MutableStateFlow<Long?>(null)
    private var forgetsFailed = 0L

    val notesNotCleared: StateFlow<Long?> = keptNotes.asStateFlow()

    fun load() {
        scope.launch { saved.load() }
    }

    fun change(edit: (Garage) -> Garage, then: () -> Unit = {}) {
        scope.launch {
            saved.update(edit)
            then()
        }
    }

    fun delete(car: CarId, removePhoto: suspend () -> Unit) {
        scope.launch {
            saved.update { it.delete(car) }
            if (!forgetNotes(car)) keptNotes.value = ++forgetsFailed
            removePhoto()
            forgetDrives(car)
        }
    }

    fun notesNoticeGone(shown: Long) {
        keptNotes.compareAndSet(shown, null)
    }

    fun search(target: CarId?, first: suspend () -> Unit = {}) {
        scanWork?.cancel()
        scanWork = scope.launch {
            first()
            scanning.search(target)
        }
    }

    fun pick(adapter: NearbyAdapter) {
        val target = when (val state = scanning.state.value) {
            is ScanState.Searching -> state.target
            is ScanState.Seen -> state.target
            else -> return
        }
        scanWork?.cancel()
        scanWork = scope.launch { scanning.read(adapter, target) }
    }

    fun use(adapter: NearbyAdapter) {
        scanWork?.cancel()
        scope.launch { watch.use(adapter) }
    }

    fun dismissScan() {
        if (scanning.state.value is ScanState.ReadingCar) return
        scanWork?.cancel()
        scope.launch { scanning.dismiss() }
    }

    fun addScannedCar(name: String) {
        scope.launch { scanning.addCar(name) }
    }

    fun claimScannedCar(car: CarId) {
        scope.launch { scanning.claim(car) }
    }

    fun notMine(check: (ReadEnd.Looked) -> Unit) {
        scope.launch { scanning.notMine()?.let(check) }
    }

    private suspend fun forgetDrives(car: CarId) {
        try {
            drives.forget(car)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.write(LogTopic.Garage, "drives of the deleted car not removed: ${e::class.simpleName} ${e.message}")
        }
    }
}
