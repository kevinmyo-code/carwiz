package app.otto.ios

import app.otto.garage.LookupProblem
import app.otto.garage.SavedCar
import app.otto.garage.VinDecode
import app.otto.garage.reportsNoOdometer
import app.otto.garage.wantsVin
import app.otto.model.Engine
import app.otto.model.OdometerReading
import app.otto.model.Units
import app.otto.model.isOld
import app.otto.model.known
import kotlin.time.Instant

class AboutCarView internal constructor(val lookup: VinLookupView, val details: KnownDetailsView, val odometer: OdometerView?, val lastRead: OdometerView?, val outvoted: OdometerView?, val reportsNoOdometer: Boolean, val fromEarlierOwnerSeconds: Double?)

sealed class VinLookupView

object LookupNeedsVinView : VinLookupView()

object LookupNotNeededView : VinLookupView()

object LookupPendingView : VinLookupView()

object LookupUnreachableView : VinLookupView()

object LookupBadAnswerView : VinLookupView()

object LookupUnknownVinView : VinLookupView()

class LookupDecodedView internal constructor(val warnings: List<String>) : VinLookupView()

class KnownDetailsView internal constructor(
    val make: String?,
    val model: String?,
    val year: Int?,
    val engine: EngineView?,
    val fuel: String?,
    val fromUser: List<String>,
)

sealed class EngineView

object ElectricMotorView : EngineView()

class CombustionView internal constructor(val liters: Double, val cylinders: Int?) : EngineView()

class OdometerView internal constructor(val distance: Int, val symbol: String, val readSeconds: Double, val source: String, val old: Boolean)

internal fun aboutCar(car: SavedCar, units: Units, now: Instant): AboutCarView =
    AboutCarView(
        lookupView(car),
        knownDetails(car),
        car.odometers.current?.let { odometerView(it, units, now) },
        car.odometers.lastRead?.let { odometerView(it, units, now) },
        car.odometers.conflict?.let { odometerView(it.told, units, now) },
        car.reportsNoOdometer,
        car.receivedAt?.let(::epochSeconds),
    )

private fun lookupView(car: SavedCar): VinLookupView = when (val decode = car.decode) {
    null -> when {
        car.vin != null -> LookupPendingView
        car.wantsVin -> LookupNeedsVinView
        else -> LookupNotNeededView
    }
    is VinDecode.Failed -> when (decode.problem) {
        LookupProblem.Unreachable -> LookupUnreachableView
        LookupProblem.BadAnswer -> LookupBadAnswerView
    }
    VinDecode.UnknownVin -> LookupUnknownVinView
    is VinDecode.Decoded -> LookupDecodedView(decode.warnings.sorted().map { it.name })
}

private fun knownDetails(car: SavedCar): KnownDetailsView {
    val details = car.details
    return KnownDetailsView(details.make, details.model, details.year, details.engine?.let(::engineView), details.fuel?.name, car.told.known().map { it.name })
}

internal fun engineView(engine: Engine): EngineView = when (engine) {
    Engine.ElectricMotor -> ElectricMotorView
    is Engine.Combustion -> CombustionView(engine.liters, engine.cylinders)
}

private fun odometerView(reading: OdometerReading, units: Units, now: Instant): OdometerView =
    OdometerView(units.distance.fromMiles(reading.miles), units.distance.symbol, epochSeconds(reading.at), reading.source.name, reading.isOld(now))
