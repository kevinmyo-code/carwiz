package app.otto.obd

import app.otto.model.Vin

data class CarScan(
    val vin: Reading<Vin>,
    val stored: Reading<List<DtcCode>>,
    val pending: Reading<List<DtcCode>>,
    val permanent: Reading<List<DtcCode>>,
    val readiness: Reading<Readiness>,
)

sealed interface ScanOutcome {
    data class Scanned(val scan: CarScan) : ScanOutcome
    data object AdapterSilent : ScanOutcome
    data object NoCar : ScanOutcome
    data object LinkLost : ScanOutcome
}

suspend fun ByteLink.scanCar(): ScanOutcome = try {
    elm327 {
        when (val start = startUp()) {
            StartUp.AdapterSilent -> ScanOutcome.AdapterSilent
            is StartUp.NoCar -> ScanOutcome.NoCar
            is StartUp.Ready -> ScanOutcome.Scanned(start.car.scan())
        }
    }
} catch (_: LinkClosedException) {
    ScanOutcome.LinkLost
}

private suspend fun Car.scan() = CarScan(
    vin = vin(),
    stored = codes(CodeKind.Stored),
    pending = codes(CodeKind.Pending),
    permanent = codes(CodeKind.Permanent),
    readiness = readiness(),
)
