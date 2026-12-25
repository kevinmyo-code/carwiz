package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.filterNotNull

internal class DriveHandovers(private val garage: SavedGarage, private val drives: DriveBook, private val log: DebugLog) {
    suspend fun run() {
        var before: Garage? = null
        garage.garage.filterNotNull().collect { after ->
            before?.let { handoversBetween(it, after) }?.forEach { move(it) }
            before = after
        }
    }

    private suspend fun move(handover: Handover) = try {
        drives.move(handover)
        log.write(LogTopic.Garage, "the drives of another car moved from car ${handover.from.value} to car ${handover.to.value}")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "the drives of another car were not all moved: ${e::class.simpleName} ${e.message}")
    }
}
