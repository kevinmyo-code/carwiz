package app.otto.car

import app.otto.garage.ReadEnd
import app.otto.garage.Scan
import app.otto.garage.VinDecode
import app.otto.garage.monitorCount
import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.obd.CarOdometer
import app.otto.obd.CarScan
import app.otto.obd.ClearedCount
import app.otto.obd.FreezeFrame
import app.otto.obd.Reading
import app.otto.obd.SinceCodesCleared
import app.otto.voice.CallCar
import app.otto.voice.GuestCar
import app.otto.voice.GuestReason
import app.otto.voice.GuestScan
import app.otto.voice.Measured
import app.otto.voice.MonitorTally
import app.otto.voice.PrePurchaseRead
import app.otto.voice.StoredFrame

fun guestScan(scan: Scan, decode: VinDecode?, units: Units) = GuestScan(
    at = scan.at,
    decoded = (decode as? VinDecode.Decoded)?.details,
    codes = scan.reads.codesForOtto(),
    notRead = scan.reads.notRead(),
    frame = frameOf(scan.reads.freezeFrame, units),
    odometerKilometres = odometerOf(scan.reads.odometer),
    prePurchase = scan.reads.sinceCleared?.let { prePurchaseRead(scan.reads, it) },
)

private fun prePurchaseRead(reads: CarScan, since: SinceCodesCleared) = PrePurchaseRead(
    stored = (reads.stored as? Reading.Read)?.value?.map(::carCode),
    permanent = (reads.permanent as? Reading.Read)?.value?.map(::carCode),
    kilometresSinceCleared = measured(since.kilometres),
    warmUpsSinceCleared = measured(since.warmUps),
    monitors = (reads.readiness as? Reading.Read)?.value?.monitorCount()?.let { MonitorTally(incomplete = it.supported - it.complete, supported = it.supported) },
)

private fun measured(read: Reading<ClearedCount>): Measured = when (read) {
    is Reading.NotRead -> Measured.Failed(reason(read))
    is Reading.Read -> Measured.Value(read.value.value.toDouble(), read.value.atLeast)
}

private fun odometerOf(read: Reading<CarOdometer>?): Measured = when (read) {
    null -> Measured.Failed(NOT_ASKED_ODOMETER)
    is Reading.NotRead -> Measured.Failed(reason(read))
    is Reading.Read -> when (val odometer = read.value) {
        CarOdometer.NotSupported -> Measured.Failed(NO_ODOMETER)
        is CarOdometer.Kilometres -> Measured.Value(odometer.value)
    }
}

private val unknownGuest = GuestCar(CarDetails.None, GuestReason.Other)

val anotherCarCall: CallCar = CallCar.Guest(unknownGuest)

fun guestCall(looked: ReadEnd.Looked, units: Units): CallCar =
    CallCar.Guest(unknownGuest.scanned(guestScan(looked.scan, looked.decode, units)))

private fun frameOf(read: Reading<FreezeFrame>?, units: Units): StoredFrame = when (read) {
    null -> StoredFrame.Unavailable(NOT_ASKED)
    is Reading.NotRead -> StoredFrame.Unavailable(reason(read))
    is Reading.Read -> when (val frame = read.value) {
        FreezeFrame.NoneStored -> StoredFrame.NoneStored
        is FreezeFrame.Stored -> storedFrame(frame, units)
    }
}

private const val NOT_ASKED = "the scan did not read the freeze frame"
private const val NOT_ASKED_ODOMETER = "the scan did not read the odometer"
private const val NO_ODOMETER = "the car does not report its odometer"
