package app.otto.ios

import app.otto.cartools.sheet
import app.otto.garage.OttosGuess
import app.otto.garage.SavedCar
import app.otto.garage.ScanShare
import app.otto.garage.SharedFrame
import app.otto.garage.noCodes
import app.otto.garage.sharedScan
import app.otto.model.OdometerReading
import app.otto.model.Units

class SharedScanView internal constructor(
    val scannedSeconds: Double,
    val vin: String?,
    val odometer: SharedOdometerView?,
    val codes: List<SharedCodeView>,
    val noCodes: Boolean,
    val codesNotRead: List<CodesFailureView>,
    val bmw: BmwCodesView?,
    val frame: SharedFrameView,
    val readiness: SharedReadinessView?,
    val lastClearSeconds: Double?,
    val guesses: List<OttosGuessView>,
)

class SharedOdometerView internal constructor(val distance: Int, val source: String, val readSeconds: Double)

class SharedCodeView internal constructor(val code: String, val kinds: List<String>, val meaning: CodeMeaningView)

sealed class SharedFrameView

class SharedFrameStoredView internal constructor(val code: String, val sheet: FrameSavedView) : SharedFrameView()

object SharedFrameNoneStoredView : SharedFrameView()

object SharedFrameNotReadView : SharedFrameView()

class SharedReadinessView internal constructor(val lightOn: Boolean, val monitors: List<MonitorRowView>)

class OttosGuessView internal constructor(val codes: List<String>, val repairs: List<String>, val callSeconds: Double)

internal fun sharedScanView(car: SavedCar, share: ScanShare, units: Units): SharedScanView? {
    val shared = car.sharedScan(share) ?: return null
    return SharedScanView(
        scannedSeconds = epochSeconds(shared.at),
        vin = shared.vin?.value,
        odometer = shared.odometer?.let { odometerView(it, units) },
        codes = shared.codes.map { active -> SharedCodeView(active.code.value, active.kinds.sortedBy { it.ordinal }.map { it.name }, codeMeaningView(active.code, car.details.make)) },
        noCodes = noCodes(shared.codes, shared.codesNotRead),
        codesNotRead = shared.codesNotRead.map(::codesFailureView),
        bmw = shared.bmwEngine?.let { bmwCodesView(it, car.details) },
        frame = frameView(shared.frame, car, units),
        readiness = shared.readiness?.let { SharedReadinessView(it.checkEngineLightOn, monitorRows(it)) },
        lastClearSeconds = shared.lastClear?.let { epochSeconds(it.at) },
        guesses = shared.guesses.map(::guessView),
    )
}

internal fun odometerView(reading: OdometerReading, units: Units) =
    SharedOdometerView(units.distance.fromMiles(reading.miles), reading.source.name, epochSeconds(reading.at))

private fun frameView(frame: SharedFrame, car: SavedCar, units: Units): SharedFrameView = when (frame) {
    is SharedFrame.Stored -> SharedFrameStoredView(frame.newest.frame.code.value, savedView(frame.newest.sheet(car.details, units)))
    SharedFrame.NoneStored -> SharedFrameNoneStoredView
    SharedFrame.NotRead -> SharedFrameNotReadView
}

private fun guessView(guess: OttosGuess) = OttosGuessView(guess.codes.map { it.value }, guess.kinds.map { it.said }, epochSeconds(guess.call))
