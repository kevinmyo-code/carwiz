package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.OdometerReadings
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.Vin
import kotlin.time.Instant

internal sealed interface GaragePart {
    data object Introduced : GaragePart

    data class OfCar(val car: AccountCarId, val piece: CarPiece) : GaragePart
}

internal sealed interface CarPiece {
    data class Identity(val name: String, val vin: Vin?) : CarPiece

    data class Details(val told: CarDetails, val notKnown: Map<CriticalDetail, Instant>) : CarPiece

    data class Odometer(val readings: OdometerReadings) : CarPiece

    data class Upkeep(val notKnown: Map<ServiceItem, Instant>, val offeredAt: Instant?, val intervals: Map<ServiceItem, ServiceInterval>) : CarPiece

    data class Logged(val entry: ServiceEntry, val copy: Int) : CarPiece

    data class Scanned(val scan: Scan) : CarPiece

    data class Cleared(val clear: CodeClear) : CarPiece

    data class Diagnosed(val diagnosis: Diagnosis) : CarPiece
}
