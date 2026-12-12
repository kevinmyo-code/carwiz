package app.otto.garage

import app.otto.model.Vin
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
        log.write(LogTopic.Garage, "decoded car ${id.value}: $decode")
        garage.update { it.decoded(id, vin, decode) }
    }
}

private fun SavedCar.needsDecode(): Boolean = when (decode) {
    null, is VinDecode.Failed -> true
    is VinDecode.Decoded, VinDecode.UnknownVin -> false
}
