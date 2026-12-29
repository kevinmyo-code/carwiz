package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull

internal class WaitingReadsFiling(private val garage: SavedGarage, private val drives: DriveBook, private val onAdapter: CarOnAdapter, private val log: DebugLog) {
    suspend fun run() = combine(onAdapter.waiting, garage.garage.filterNotNull()) { waiting, _ -> waiting }.collect { waiting ->
        waiting.forEach { (vin, reads) -> file(vin, reads) }
    }

    private suspend fun file(vin: Vin, reads: WaitingReads) = try {
        garage.edit { before -> before.filing(vin, reads).let { it to it.carWith(vin)?.id } }?.let { owner -> gaveTo(owner, vin, reads) } ?: Unit
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "what waits for a new car was not filed: ${e::class.simpleName} ${e.message}")
    }

    private suspend fun gaveTo(owner: CarId, vin: Vin, reads: WaitingReads) {
        reads.drives.values.map { it.of(owner) }.forEach { drive ->
            drives.save(drive)
            garage.update { it.drove(drive) }
        }
        onAdapter.filedWaiting(vin, reads)
        log.write(LogTopic.Garage, "car ${owner.value} took what waited for it: scans=${reads.scans.size} drives=${reads.drives.size}")
    }
}
