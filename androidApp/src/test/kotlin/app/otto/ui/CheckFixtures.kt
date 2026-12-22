package app.otto.ui

import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.Drive
import app.otto.model.Engine
import app.otto.model.Gearbox
import app.otto.model.Induction
import app.otto.model.Plant
import app.otto.model.Transmission
import app.otto.model.Vin
import app.otto.voice.CarCode
import app.otto.voice.GuestCar
import app.otto.voice.GuestOdometer
import app.otto.voice.GuestReason
import app.otto.voice.GuestScan
import app.otto.voice.GuestVin
import app.otto.voice.Measured
import app.otto.voice.MonitorTally
import app.otto.voice.PrePurchaseRead
import app.otto.voice.StoredFrame
import app.otto.voice.VehicleKey
import app.otto.voice.VinLookup
import app.otto.voice.check.CarCheck
import app.otto.voice.check.CheckStep
import app.otto.voice.check.ComplaintCount
import app.otto.voice.check.ModelRecord
import app.otto.voice.check.VinEntry
import kotlin.time.Instant

val noCheckActions = CarCheckActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, ScanActions({}, {}, {}, {}, {}))

val adVin = Vin.parse("1HGCV1F3XJA000417")!!
val dashVin = Vin.parse("1HGCV1F1XJA009052")!!

val soldAccord = CarDetails(
    "Honda",
    "Accord",
    2018,
    Engine.Combustion(1.5, 4, induction = Induction.Turbocharged),
    null,
    Build(trim = "Sport", drive = Drive.FrontWheel, transmission = Transmission(Gearbox.Cvt, null), plant = Plant("Marysville", "Ohio")),
)

val adLookup = GuestVin.LookedUp(adVin, VinLookup.Decoded(soldAccord))

val misfireCode = CarCode("P0301", "Cylinder 1 misfire detected")

val clearedRecently = GuestScan(
    at = Instant.parse("2026-12-22T15:00:00Z"),
    vin = adLookup,
    codes = emptyList(),
    storedCodesRead = true,
    notRead = emptyList(),
    frame = StoredFrame.NoneStored,
    odometer = GuestOdometer.Kilometres(135_522.0),
    prePurchase = PrePurchaseRead(emptyList(), emptyList(), Measured.Value(19.3), Measured.Value(2.0), MonitorTally(incomplete = 3, supported = 8)),
)

val accordRecord = ModelRecord.Found(
    VehicleKey("Honda", "Accord", 2018),
    recalls = 6,
    complaints = listOf(ComplaintCount("Engine", 569), ComplaintCount("Forward collision avoidance", 1346)),
)

fun checked(
    given: GuestVin.LookedUp? = adLookup,
    scan: GuestScan? = null,
    reason: GuestReason = GuestReason.Buying,
    record: ModelRecord = accordRecord,
    entry: VinEntry? = null,
    step: CheckStep = CheckStep.Waiting,
) = CarCheck.Known(0, GuestCar(CarDetails.None, reason, scan, given), record, entry, step)
