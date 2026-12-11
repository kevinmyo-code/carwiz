package app.otto.obd

import app.otto.model.Vin
import kotlin.time.TimeSource

data class CarScan(
    val vin: Reading<Vin>,
    val stored: Reading<List<DtcCode>>,
    val pending: Reading<List<DtcCode>>,
    val permanent: Reading<List<DtcCode>>,
    val readiness: Reading<Readiness>,
)

sealed interface ScanOutcome {
    data class Scanned(val profile: AdapterProfile, val scan: CarScan) : ScanOutcome
    data object AdapterSilent : ScanOutcome
    data class NoCar(val profile: AdapterProfile) : ScanOutcome
    data object LinkLost : ScanOutcome
}

suspend fun ByteLink.scanCar(
    known: AdapterProfile? = null,
    log: DebugLog = DebugLog.Off,
    time: TimeSource = TimeSource.Monotonic,
): ScanOutcome = try {
    elm327(log, time) {
        when (val start = startUp(known)) {
            StartUp.AdapterSilent -> ScanOutcome.AdapterSilent
            is StartUp.NoCar -> ScanOutcome.NoCar(start.profile)
            is StartUp.Ready -> ScanOutcome.Scanned(start.profile, start.car.scan())
        }
    }
} catch (_: LinkClosedException) {
    log.write(LogTopic.Elm, "link closed")
    ScanOutcome.LinkLost
}

private suspend fun Car.scan() = CarScan(
    vin = vin(),
    stored = codes(CodeKind.Stored),
    pending = codes(CodeKind.Pending),
    permanent = codes(CodeKind.Permanent),
    readiness = readiness(),
)
