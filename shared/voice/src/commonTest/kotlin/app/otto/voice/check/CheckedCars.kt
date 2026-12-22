package app.otto.voice.check

import app.otto.model.CarDetails
import app.otto.model.Vin
import app.otto.voice.CarCode
import app.otto.voice.GuestOdometer
import app.otto.voice.GuestScan
import app.otto.voice.Measured
import app.otto.voice.MonitorTally
import app.otto.voice.PrePurchaseRead
import app.otto.voice.StoredFrame
import app.otto.voice.lookedUp
import kotlin.time.Instant

internal val adVin = Vin.parse("1HGCM82633A004352")!!
internal val dashVin = Vin.parse("4T1BF1FK0HU000001")!!
internal val accord = CarDetails("Honda", "Accord", 2003, null, null)
internal val camry = CarDetails("Toyota", "Camry", 2017, null, null)
internal val misfire = CarCode("P0300", "Random/multiple cylinder misfire detected")

internal val clearedLongAgo = PrePurchaseRead(
    stored = emptyList(),
    permanent = emptyList(),
    kilometresSinceCleared = Measured.Value(4_000.0),
    warmUpsSinceCleared = Measured.Value(120.0),
    monitors = MonitorTally(incomplete = 0, supported = 8),
)

internal val clearedLastWeek = clearedLongAgo.copy(kilometresSinceCleared = Measured.Value(19.0))

internal val cleanScan = GuestScan(
    at = Instant.parse("2026-12-22T15:00:00Z"),
    vin = lookedUp(accord, vin = adVin),
    codes = emptyList(),
    storedCodesRead = true,
    notRead = emptyList(),
    frame = StoredFrame.NoneStored,
    odometer = GuestOdometer.Kilometres(98_548.0),
    prePurchase = clearedLongAgo,
)
