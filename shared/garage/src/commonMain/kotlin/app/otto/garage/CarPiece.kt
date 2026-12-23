package app.otto.garage

import app.otto.model.BeforeService
import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.OdometerReading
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
    data class Identity(val vin: Vin?) : CarPiece

    data class Named(val name: String, val byOtto: Boolean) : CarPiece

    data class Told(val field: ToldField, val details: CarDetails) : CarPiece

    data class OdometerTold(val reading: OdometerReading, val beforeService: BeforeService?) : CarPiece

    data class OdometerRead(val reading: OdometerReading, val conflictConfirmed: Boolean) : CarPiece

    data class Interval(val item: ServiceItem, val interval: ServiceInterval) : CarPiece

    sealed interface Noted : CarPiece {
        val at: Instant
    }

    data class NotKnown(val detail: CriticalDetail, override val at: Instant) : Noted

    data class ServiceNotKnown(val item: ServiceItem, override val at: Instant) : Noted

    data class QuickCheck(override val at: Instant) : Noted

    data class Received(override val at: Instant) : Noted

    data class Logged(val entry: ServiceEntry, val copies: Int) : CarPiece {
        companion object {
            const val MOST_COPIES = 100
        }
    }

    data class Scanned(val scan: Scan) : CarPiece

    data class Cleared(val clear: CodeClear) : CarPiece

    data class Diagnosed(val diagnosis: Diagnosis) : CarPiece

    data class LeftFactoryWith(val sheet: BuildSheet) : CarPiece
}
