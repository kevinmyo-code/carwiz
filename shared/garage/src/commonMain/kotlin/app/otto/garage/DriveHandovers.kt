package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.filterNotNull

internal class DriveHandovers(private val garage: SavedGarage, private val drives: DriveBook, private val log: DebugLog) {
    suspend fun run() = garage.garage.filterNotNull().collect { saved ->
        saved.handovers.forEach { move(it, stillWanted = saved.car(it.to) != null) }
    }

    private suspend fun move(handover: Handover, stillWanted: Boolean) = try {
        if (stillWanted) drives.move(handover)
        garage.update { it.copy(handovers = it.handovers - handover) }
        log.write(LogTopic.Garage, "the drives of another car moved from car ${handover.from.value} to car ${handover.to.value}")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "the drives of another car were not all moved: ${e::class.simpleName} ${e.message}")
    }
}
