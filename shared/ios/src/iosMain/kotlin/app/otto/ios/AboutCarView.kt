package app.otto.ios

import app.otto.garage.LookupProblem
import app.otto.garage.SavedCar
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Units
import app.otto.model.isOld
import kotlin.time.Instant

class AboutCarView internal constructor(val lookup: VinLookupView, val odometer: OdometerView?)

sealed class VinLookupView

object LookupNeedsVinView : VinLookupView()

object LookupPendingView : VinLookupView()

object LookupUnreachableView : VinLookupView()

object LookupBadAnswerView : VinLookupView()

object LookupUnknownVinView : VinLookupView()

class LookupDecodedView internal constructor(
    val warnings: List<String>,
    val make: String?,
    val model: String?,
    val year: Int?,
    val engine: EngineView?,
    val fuel: String?,
) : VinLookupView()

sealed class EngineView

object ElectricMotorView : EngineView()

class CombustionView internal constructor(val liters: Double, val cylinders: Int?) : EngineView()

class OdometerView internal constructor(val distance: Int, val symbol: String, val readSeconds: Double, val fromCar: Boolean, val old: Boolean)

internal fun aboutCar(car: SavedCar, units: Units, now: Instant): AboutCarView =
    AboutCarView(lookupView(car), car.odometers.current?.let { odometerView(it, units, now) })

private fun lookupView(car: SavedCar): VinLookupView = when (val decode = car.decode) {
    null -> if (car.vin == null) LookupNeedsVinView else LookupPendingView
    is VinDecode.Failed -> when (decode.problem) {
        LookupProblem.Unreachable -> LookupUnreachableView
        LookupProblem.BadAnswer -> LookupBadAnswerView
    }
    VinDecode.UnknownVin -> LookupUnknownVinView
    is VinDecode.Decoded -> decodedView(decode)
}

private fun decodedView(decode: VinDecode.Decoded): LookupDecodedView {
    val details: CarDetails = decode.details
    return LookupDecodedView(decode.warnings.sorted().map { it.name }, details.make, details.model, details.year, details.engine?.let(::engineView), details.fuel?.name)
}

private fun engineView(engine: Engine): EngineView = when (engine) {
    Engine.ElectricMotor -> ElectricMotorView
    is Engine.Combustion -> CombustionView(engine.liters, engine.cylinders)
}

private fun odometerView(reading: OdometerReading, units: Units, now: Instant): OdometerView =
    OdometerView(units.distance.fromMiles(reading.miles), units.distance.symbol, epochSeconds(reading.at), reading.source == OdometerSource.Car, reading.isOld(now))
