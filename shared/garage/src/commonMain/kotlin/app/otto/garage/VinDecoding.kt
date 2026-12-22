package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.model.known
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlinx.coroutines.flow.filterNotNull

class VinDecoding(private val garage: SavedGarage, private val decoder: VinDecoder, private val log: DebugLog = DebugLog.Off) {
    suspend fun run() {
        val tried = mutableSetOf<Pair<CarId, Vin>>()
        garage.load()
        garage.garage.filterNotNull().collect { current ->
            current.cars.forEach { car ->
                val vin = car.vin ?: return@forEach
                if (car.needsDecode(triedBefore = car.id to vin in tried)) {
                    tried += car.id to vin
                    decode(car.id, vin)
                }
            }
        }
    }

    private suspend fun decode(id: CarId, vin: Vin) {
        val decode = decoder.decode(vin)
        log.write(LogTopic.Garage, "decoded car ${id.value}: ${if (decode is VinDecode.Decoded) "Decoded" else decode}")
        garage.update { it.decoded(id, vin, decode) }
    }
}

private fun SavedCar.needsDecode(triedBefore: Boolean): Boolean = when (val last = decode) {
    null -> true
    is VinDecode.Failed, VinDecode.UnknownVin -> !triedBefore
    is VinDecode.Decoded -> (last.details.isPartial() || !last.factoryAsked) && !triedBefore
}

private fun CarDetails.isPartial(): Boolean = !known().containsAll(detailsFromTheVin)
