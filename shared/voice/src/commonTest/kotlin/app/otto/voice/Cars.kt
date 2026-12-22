package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.RepairKind
import app.otto.model.ScanHistory
import kotlin.time.Instant

val gtiWithACatalystCode = CarSnapshot.Scanned(
    car = "GTI",
    at = Instant.parse("2026-12-11T08:00:00Z"),
    asOf = Instant.parse("2026-12-11T09:30:00Z"),
    codes = listOf(CarCode("P0420", "Catalyst efficiency below threshold, bank 1")),
    notRead = emptyList(),
    setup = CarSetup(
        CarDetails("VOLKSWAGEN", "Golf GTI", 2019, Engine.Combustion(2.0, 4), Fuel.Gasoline),
        OdometerFacts(
            OdometerReadings.of(OdometerReading(Miles(41_200), Instant.parse("2026-12-01T09:00:00Z"), OdometerSource.Told)),
            asOf = Instant.parse("2026-12-11T09:30:00Z"),
        ),
        gaps = emptyList(),
    ),
    history = ScanHistory.ofOneScan(Instant.parse("2026-12-11T08:00:00Z"), listOf(CarCode("P0420", "Catalyst efficiency below threshold, bank 1"))),
    id = CarId("GTI"),
)

val gtiNotSetUp = CarSnapshot.NotScanned(
    "GTI",
    CarSetup(CarDetails.None, odometer = null, gaps = CriticalDetail.entries.map { CriticalGap.Missing(it) }),
    id = CarId("GTI"),
)

val gtiClearAfterARepair = gtiWithACatalystCode.copy(at = Instant.parse("2026-12-11T17:30:00Z"), asOf = Instant.parse("2026-12-11T18:00:00Z"), codes = emptyList())

val civicWithTwoCodes = gtiWithACatalystCode.copy(
    car = "Civic",
    codes = listOf(CarCode("P0301", "Cylinder 1 misfire detected"), CarCode("P0171", "System too lean, bank 1")),
)

val gtiWithTheSameCodeTwice = gtiWithACatalystCode.copy(codes = gtiWithACatalystCode.codes.orEmpty() + gtiWithACatalystCode.codes.orEmpty())

val obdLinkConnected = AdapterSeen.ConnectedNow("OBDLink CX")

val misfireFrame = StoredFrame.Frame(
    code = "P0301",
    meaning = "Cylinder 1 misfire detected",
    values = listOf(
        FrameValue("engine speed", "rpm", 0, Measured.Value(1726.0)),
        FrameValue("coolant temperature", "°F", 0, Measured.Value(181.4)),
        FrameValue("vehicle speed", "mph", 0, Measured.Failed("no data")),
    ),
    notInFrame = emptyList(),
)

val civicWithAMisfireFrame = civicWithTwoCodes.copy(id = CarId("Civic"), savedFrame = SavedFrame(misfireFrame, Instant.parse("2026-12-11T08:00:00Z")))

val gtiWithAnOpenDiagnosis = gtiWithACatalystCode.copy(
    setup = gtiWithACatalystCode.setup.copy(openCodedDiagnoses = listOf(CallDiagnosis(listOf("P0420"), listOf(RepairKind.Catalyst)))),
)
