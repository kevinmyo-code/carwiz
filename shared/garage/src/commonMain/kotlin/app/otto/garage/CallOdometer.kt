package app.otto.garage

import app.otto.obd.CarOdometer
import app.otto.obd.DebugLog
import app.otto.obd.LinkClosedException
import app.otto.obd.LogTopic
import app.otto.obd.ReadyAdapter
import app.otto.obd.Reading
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

class CallOdometer(private val save: suspend (OdometerFromCar) -> Unit, private val log: DebugLog = DebugLog.Off) {
    suspend fun run(callUp: Flow<Boolean>, adapter: Flow<ReadyAdapter?>) {
        callUp.distinctUntilChanged().collectLatest { up ->
            if (!up) return@collectLatest
            var asked = false
            adapter.collectLatest { ready -> if (ready != null && !asked) asked = askOnce(ready) }
        }
    }

    private suspend fun askOnce(ready: ReadyAdapter): Boolean = try {
        when (val odometer = ready.odometer()) {
            is Reading.NotRead -> log("odometer not read for the call: $odometer, not asked again in this call")
            is Reading.Read -> when (val value = odometer.value) {
                CarOdometer.NotSupported -> log("the car does not report its odometer")
                is CarOdometer.Kilometres -> saveWithVin(ready, value)
            }
        }
        true
    } catch (_: LinkClosedException) {
        log("link closed during the odometer read, asking again after the reconnect")
        false
    }

    private suspend fun saveWithVin(ready: ReadyAdapter, odometer: CarOdometer.Kilometres) {
        when (val vin = ready.vin()) {
            is Reading.Read -> save(OdometerFromCar(vin.value, odometer))
            is Reading.NotRead -> log("odometer from the car not saved: the VIN was not read ($vin)")
        }
    }

    private fun log(message: String) = log.write(LogTopic.Live, message)
}
