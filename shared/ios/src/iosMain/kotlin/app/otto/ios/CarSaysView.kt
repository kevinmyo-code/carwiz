package app.otto.ios

import app.otto.cartools.CodeRepair
import app.otto.cartools.codeRepair
import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.obd.BmwCode
import app.otto.obd.DtcCode
import app.otto.voice.BmwEngineCodes
import app.otto.voice.CarCode
import app.otto.voice.GuestCar
import app.otto.voice.GuestOdometer
import app.otto.voice.check.SinceClear
import app.otto.voice.check.foundCodes
import app.otto.voice.check.missesStoredCodes
import app.otto.voice.check.sinceClear
import app.otto.voice.check.vinNote
import kotlin.math.roundToInt

class CarSaysView internal constructor(
    val codes: List<FoundCodeView>?,
    val storedNotRead: Boolean,
    val bmwNotRead: Boolean,
    val selfChecks: SelfChecksView?,
    val sinceClear: SinceClearView?,
    val mileage: MileageView,
    val vinNote: String?,
)

class FoundCodeView internal constructor(val code: String, val pending: Boolean, val meaning: FoundMeaningView, val repair: CodeRepairView?)

class CodeRepairView internal constructor(val causes: List<String>, val fix: String, val costLow: Int, val costHigh: Int)

sealed class FoundMeaningView

class GenericFoundMeaningView internal constructor(val meaning: CodeMeaningView) : FoundMeaningView()

class BmwFoundMeaningView internal constructor(val meaning: BmwMeaningView) : FoundMeaningView()

class SelfChecksView internal constructor(val unfinished: Int, val supported: Int)

class DistanceView internal constructor(val distance: Int, val symbol: String)

sealed class MileageView

class MileageReadView internal constructor(val driven: DistanceView) : MileageView()

object MileageNotReportedView : MileageView()

object MileageNotReadView : MileageView()

sealed class SinceClearView

object ClearNotReadView : SinceClearView()

class DrivenSinceClearView internal constructor(val driven: DistanceView, val atLeast: Boolean) : SinceClearView()

class DrivesSinceClearView internal constructor(val drives: Int, val atLeast: Boolean) : SinceClearView()

internal fun carSaysView(guest: GuestCar, units: Units): CarSaysView? {
    val read = guest.scan ?: return null
    return CarSaysView(
        codes = read.foundCodes?.map { FoundCodeView(it.code, it.pendingOnly, foundMeaning(it, guest.details), codeRepair(it.code, guest.details)?.let(::codeRepairView)) },
        storedNotRead = read.missesStoredCodes,
        bmwNotRead = read.bmwCodes is BmwEngineCodes.NotRead,
        selfChecks = read.prePurchase?.monitors?.let { SelfChecksView(it.incomplete, it.supported) },
        sinceClear = read.sinceClear?.let { sinceClearView(it, units) },
        mileage = mileageView(read.odometer, units),
        vinNote = guest.vinNote?.name,
    )
}

private fun codeRepairView(repair: CodeRepair) = CodeRepairView(repair.causes.map(String::capitalized), repair.fix, repair.costLowUsd, repair.costHighUsd)

private fun foundMeaning(code: CarCode, car: CarDetails): FoundMeaningView {
    val shared = DtcCode.parse(code.code)
    if (shared != null) return GenericFoundMeaningView(codeMeaningView(shared, car.make))
    return BmwCode.parse(code.code)?.let { BmwFoundMeaningView(bmwMeaningView(it, car)) } ?: GenericFoundMeaningView(KnownMeaningView(code.meaning))
}

private fun sinceClearView(since: SinceClear, units: Units): SinceClearView = when (since) {
    SinceClear.NotRead -> ClearNotReadView
    is SinceClear.Driven -> DrivenSinceClearView(distanceView(since.kilometres, units), since.atLeast)
    is SinceClear.WarmedUp -> DrivesSinceClearView(since.times, since.atLeast)
}

private fun mileageView(odometer: GuestOdometer, units: Units): MileageView = when (odometer) {
    is GuestOdometer.Kilometres -> MileageReadView(distanceView(odometer.value, units))
    GuestOdometer.NotReported -> MileageNotReportedView
    is GuestOdometer.NotRead -> MileageNotReadView
}

private fun distanceView(kilometres: Double, units: Units): DistanceView =
    DistanceView(units.distance.fromKilometres(kilometres).roundToInt(), units.distance.symbol)
