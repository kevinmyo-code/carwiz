package app.otto.obd

import app.otto.model.Vin

data class CarScan(
    val vin: Reading<Vin>,
    val stored: Reading<List<DtcCode>>,
    val pending: Reading<List<DtcCode>>,
    val permanent: Reading<List<DtcCode>>,
    val readiness: Reading<Readiness>,
    val odometer: Reading<CarOdometer>?,
    val freezeFrame: Reading<FreezeFrame>? = null,
) {
    internal val carAnsweredNothing: Boolean
        get() = listOfNotNull(vin, stored, pending, permanent, readiness, odometer).all { it == Reading.NotRead.NoData }
}

sealed interface ScanOutcome {
    data class Scanned(val profile: AdapterProfile, val scan: CarScan) : ScanOutcome
    data object AdapterSilent : ScanOutcome
    data class NoCar(val profile: AdapterProfile) : ScanOutcome
    data class NewStandard(val profile: AdapterProfile) : ScanOutcome
    data object LinkLost : ScanOutcome
}
