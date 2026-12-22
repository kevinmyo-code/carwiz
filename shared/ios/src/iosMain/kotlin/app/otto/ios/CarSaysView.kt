package app.otto.ios

import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.obd.BmwCode
import app.otto.obd.DtcCode
import app.otto.voice.BmwEngineCodes
import app.otto.voice.CarCode
import app.otto.voice.GuestCar
import app.otto.voice.Measured
import app.otto.voice.VinCheck
import app.otto.voice.check.SinceClear
import app.otto.voice.check.foundCodes
import app.otto.voice.check.missesStoredCodes
import app.otto.voice.check.sinceClear
import kotlin.math.roundToInt

class CarSaysView internal constructor(
    val codes: List<FoundCodeView>?,
    val storedNotRead: Boolean,
    val bmwNotRead: Boolean,
    val selfChecks: SelfChecksView?,
    val sinceClear: SinceClearView?,
    val mileage: DistanceView?,
    val vinNote: String?,
)

class FoundCodeView internal constructor(val code: String, val pending: Boolean, val meaning: FoundMeaningView)

sealed class FoundMeaningView

class GenericFoundMeaningView internal constructor(val meaning: CodeMeaningView) : FoundMeaningView()

class BmwFoundMeaningView internal constructor(val meaning: BmwMeaningView) : FoundMeaningView()

class SelfChecksView internal constructor(val unfinished: Int, val supported: Int)

class DistanceView internal constructor(val distance: Int, val symbol: String)

sealed class SinceClearView

object ClearNotReadView : SinceClearView()

class DrivenSinceClearView internal constructor(val driven: DistanceView, val atLeast: Boolean) : SinceClearView()

class DrivesSinceClearView internal constructor(val drives: Int, val atLeast: Boolean) : SinceClearView()

internal fun carSaysView(guest: GuestCar, units: Units): CarSaysView? {
    val read = guest.scan ?: return null
    return CarSaysView(
        codes = read.foundCodes?.map { FoundCodeView(it.code, it.pendingOnly, foundMeaning(it, guest.details)) },
        storedNotRead = read.missesStoredCodes,
        bmwNotRead = read.bmwCodes is BmwEngineCodes.NotRead,
        selfChecks = read.prePurchase?.monitors?.let { SelfChecksView(it.incomplete, it.supported) },
        sinceClear = read.sinceClear?.let { sinceClearView(it, units) },
        mileage = (read.odometerKilometres as? Measured.Value)?.let { distanceView(it.value, units) },
        vinNote = vinNote(guest)?.name,
    )
}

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

private fun distanceView(kilometres: Double, units: Units): DistanceView =
    DistanceView(units.distance.fromKilometres(kilometres).roundToInt(), units.distance.symbol)

private enum class VinNote { Matches, Differs, Missing }

private fun vinNote(guest: GuestCar): VinNote? = when (guest.vinCheck) {
    VinCheck.Matches -> VinNote.Matches
    VinCheck.Differs -> VinNote.Differs
    VinCheck.CarGaveNone -> VinNote.Missing
    VinCheck.NoneGiven -> VinNote.Missing.takeIf { guest.scan?.vin == null }
    VinCheck.NotReadYet -> null
}
