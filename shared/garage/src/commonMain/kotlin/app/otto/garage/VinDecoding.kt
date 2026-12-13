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
            current.cars
                .mapNotNull { car -> car.vin?.takeIf { car.needsDecode() }?.let { car.id to it } }
                .filter(tried::add)
                .forEach { (id, vin) -> decode(id, vin) }
        }
    }

    private suspend fun decode(id: CarId, vin: Vin) {
        val decode = decoder.decode(vin)
        log.write(LogTopic.Garage, "decoded car ${id.value}: ${if (decode is VinDecode.Decoded) "Decoded" else decode}")
        garage.update { it.decoded(id, vin, decode) }
    }
}

private fun SavedCar.needsDecode(): Boolean = when (val last = decode) {
    null, is VinDecode.Failed, VinDecode.UnknownVin -> true
    is VinDecode.Decoded -> last.details.isPartial()
}

private fun CarDetails.isPartial(): Boolean = !known().containsAll(detailsFromTheVin)
