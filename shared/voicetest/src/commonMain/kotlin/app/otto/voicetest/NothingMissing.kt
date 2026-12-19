package app.otto.voicetest

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.ScanHistory
import app.otto.voice.CarCode
import app.otto.voice.CarSetup
import app.otto.voice.CarSnapshot
import kotlin.time.Instant

val nothingMissing = CarSetup(CarDetails.None, odometer = null, gaps = emptyList())

fun scannedWithNothingMissing(car: String, at: Instant, asOf: Instant, codes: List<CarCode>, notRead: List<String> = emptyList()): CarSnapshot.Scanned =
    CarSnapshot.Scanned(car, at, asOf, codes, notRead, nothingMissing, ScanHistory.ofOneScan(at, codes), id = CarId(car))
