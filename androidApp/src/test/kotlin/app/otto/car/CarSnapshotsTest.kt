package app.otto.car

import app.otto.cartools.carSnapshot
import app.otto.garage.Garage
import app.otto.garage.Scan
import app.otto.garage.SelectedCar
import app.otto.garage.VinDecode
import app.otto.garage.buildFactsTold
import app.otto.garage.logService
import app.otto.garage.serviceNotKnown
import app.otto.model.Build
import app.otto.model.BuildFacts
import app.otto.model.CarDetails
import app.otto.model.CodeHistory
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.DecodeWarning
import app.otto.model.DoneWhen
import app.otto.model.Engine
import app.otto.model.EntrySource
import app.otto.model.ExactCar
import app.otto.model.Fuel
import app.otto.model.InLatestScan
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.Plant
import app.otto.model.ScanHistory
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import app.otto.ui.car
import app.otto.ui.codes
import app.otto.ui.reads
import app.otto.voice.CarCode
import app.otto.voice.CarSetup
import app.otto.voice.CarSnapshot
import app.otto.voice.FrameValue
import app.otto.voice.MeaningSource
import app.otto.voice.Measured
import app.otto.voice.OdometerFacts
import app.otto.voice.SavedFrame
import app.otto.voice.SmogMonitors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class CarSnapshotsTest {
    private val at = Instant.parse("2026-12-11T08:00:00Z")
    private val noHistory = ServiceItem.entries.map(ServiceDue::NoHistory)
    private val nothingKnown =
        CarSetup(CarDetails.None, odometer = null, gaps = CriticalDetail.entries.map { CriticalGap.Missing(it) }, quickCheck = ServiceItem.entries, due = noHistory)

    @Test
    fun ottoGetsTheCarsDetailsItsOdometerAndWhatIsStillMissing() {
        val decoded = CarDetails("TOYOTA", "Corolla", 2018, engine = null, fuel = null)
        val oldReading = OdometerReading(Miles(64_000), at - 31.days, OdometerSource.Told)
        val corolla = car("Corolla").copy(
            decode = VinDecode.Decoded(decoded, warnings = emptySet()),
            told = CarDetails(null, null, null, null, Fuel.Hybrid),
            odometers = OdometerReadings.of(oldReading),
        )
        assertEquals(
            CarSetup(
                decoded.copy(fuel = Fuel.Hybrid),
                OdometerFacts(OdometerReadings.of(oldReading), asOf = at),
                listOf(CriticalGap.Missing(CriticalDetail.Engine), CriticalGap.StaleOdometer(oldReading)),
                quickCheck = ServiceItem.entries,
                due = noHistory,
            ),
            (carSnapshot(Garage(cars = listOf(corolla), selected = SelectedCar.Own(corolla.id)), at, Units.UsCustomary) as CarSnapshot.NotScanned).setup,
        )
    }

    @Test
    fun aDecodeWithAWrongCheckDigitReachesOttoAsADoubtfulEngine() {
        val prius = CarDetails("TOYOTA", "Prius", 2010, Engine.Combustion(1.8, 4, code = "2ZR-FXE"), Fuel.Hybrid)
        val car = car("Prius").copy(decode = VinDecode.Decoded(prius, warnings = setOf(DecodeWarning.CheckDigitWrong)))
        val setup = (carSnapshot(Garage(cars = listOf(car), selected = SelectedCar.Own(car.id)), at, Units.UsCustomary) as CarSnapshot.NotScanned).setup
        assertEquals(setOf(DecodeWarning.CheckDigitWrong), setup.decodeWarnings)
        assertEquals(ExactCar.Doubtful, setup.exact)
    }

    @Test
    fun aScannedCarCarriesTheBuildFactsOttoOwesUntilTheyAreTold() {
        val build = Build(plant = Plant("Dearborn", "Michigan", "United States"), horsepower = 365)
        val truck = car("Truck").copy(
            decode = VinDecode.Decoded(CarDetails("Ford", "F-150", 2016, Engine.Combustion(3.5, 6), Fuel.Gasoline, build), warnings = emptySet()),
            scans = listOf(Scan(at, reads(stored = codes("P0420")))),
        )
        fun owed(garage: Garage) = (carSnapshot(garage, at, Units.UsCustomary) as CarSnapshot.Scanned).setup.buildToTell
        val garage = Garage(cars = listOf(truck), selected = SelectedCar.Own(truck.id))
        assertEquals(BuildFacts("F-150", Engine.Combustion(3.5, 6), build), owed(garage))
        assertNull(owed(garage.buildFactsTold(truck.id, at)))
    }

    @Test
    fun aFreshReadingFromTheCarMeansOttoDoesNotAskForTheOdometer() {
        val told = OdometerReading(Miles(64_000), at - 90.days, OdometerSource.Told)
        val fromCar = OdometerReading(Miles(70_000), at - 1.days, OdometerSource.Car)
        val corolla = car("Corolla").copy(odometers = OdometerReadings.of(told, fromCar))
        val setup = (carSnapshot(Garage(cars = listOf(corolla), selected = SelectedCar.Own(corolla.id)), at, Units.UsCustomary) as CarSnapshot.NotScanned).setup
        assertEquals(OdometerFacts(OdometerReadings.of(told, fromCar), asOf = at), setup.odometer)
        assertTrue(setup.gaps.none { it.detail == CriticalDetail.Odometer }, "${setup.gaps}")
    }

    @Test
    fun noGarageOrNoSelectedCarIsNoCar() {
        assertEquals(CarSnapshot.NoCar, carSnapshot(null, at, Units.UsCustomary))
        assertEquals(CarSnapshot.NoCar, carSnapshot(Garage(cars = listOf(car("GTI"))), at, Units.UsCustomary))
    }

    @Test
    fun aSelectedCarWithNoScanIsNotScanned() {
        val notRead = nothingKnown.copy(gaps = listOf(CriticalGap.Missing(CriticalDetail.Odometer)), readFirst = CriticalDetail.entries - CriticalDetail.Odometer)
        assertEquals(CarSnapshot.NotScanned("GTI", notRead, id = CarId("GTI")), carSnapshot(Garage(cars = listOf(car("GTI")), selected = SelectedCar.Own(CarId("GTI"))), at, Units.UsCustomary))
    }

    @Test
    fun withAnotherCarPickedTheGarageSnapshotHoldsNoGarageCar() {
        assertEquals(CarSnapshot.NoCar, carSnapshot(Garage(cars = listOf(car("GTI")), selected = SelectedCar.AnotherCar(CarId("GTI"))), at, Units.UsCustomary))
    }

    @Test
    fun theLatestScanGivesEachActiveCodeWithItsMeaningAndWhatWasNotRead() {
        val latest = Scan(at, reads(stored = codes("P0420"), pending = codes("P0420", "P1234"), permanent = Reading.NotRead.NoData))
        val gti = car("GTI").copy(scans = listOf(latest))
        val active = listOf(CarCode("P0420", "Catalyst System Efficiency Below Threshold Bank 1"), CarCode("P1234", "Maker-specific code, not in the generic list, in the fuel and air metering group", source = MeaningSource.MakerUnknown))
        val marked = listOf(active[0], active[1].copy(pendingOnly = true))
        assertEquals(
            CarSnapshot.Scanned(car = "GTI", at = at, asOf = at, codes = marked, notRead = listOf("permanent codes (the car's computer did not answer that request; it may not support it)"), setup = nothingKnown, history = ScanHistory.ofOneScan(at, active), id = CarId("GTI"), monitors = SmogMonitors(supported = 2, notComplete = listOf("evaporative system"), engineLightOn = false)),
            carSnapshot(Garage(cars = listOf(gti), selected = SelectedCar.Own(gti.id)), at, Units.UsCustomary),
        )
    }

    @Test
    fun aMakerCodeOnTheSelectedCarReadsTheListOfItsMakeInTheCodesAndTheHistory() {
        val truck = car("F-150").copy(scans = listOf(Scan(at, reads(stored = codes("P1450")))), told = CarDetails("FORD", "F-150", 2021, null, Fuel.Gasoline))
        val snapshot = carSnapshot(Garage(cars = listOf(truck), selected = SelectedCar.Own(truck.id)), at, Units.UsCustomary) as CarSnapshot.Scanned
        val ford = CarCode("P1450", "Inability of Evaporative Emission Control System to Bleed Fuel Tank (Ford maker code, from a public list)", source = MeaningSource.MakerList)
        assertEquals(listOf(ford), snapshot.codes)
        assertEquals(ScanHistory.ofOneScan(at, listOf(ford)), snapshot.history)
    }

    @Test
    fun ottoGetsEachCodeFromEveryScanWithItsMeaningAndWhetherTheLatestScanStillHasIt() {
        val older = Scan(at - 2.days, reads(stored = codes("P0171")))
        val latest = Scan(at, reads(stored = codes("P0420")))
        val gti = car("GTI").copy(scans = listOf(older, latest))
        val history = (carSnapshot(Garage(cars = listOf(gti), selected = SelectedCar.Own(gti.id)), at, Units.UsCustomary) as CarSnapshot.Scanned).history
        assertEquals(
            ScanHistory(
                scans = 2,
                first = at - 2.days,
                last = at,
                codes = listOf(
                    CodeHistory(CarCode("P0420", "Catalyst System Efficiency Below Threshold Bank 1"), at, at, null, InLatestScan.Present),
                    CodeHistory(CarCode("P0171", "System Too Lean Bank 1"), at - 2.days, at - 2.days, null, InLatestScan.NotPresent(since = at, monitorsReset = false)),
                ),
                odometer = null,
            ),
            history,
        )
    }

    @Test
    fun everyReadingThatFailedIsNamedWithWhyItFailed() {
        val nothing = reads(stored = Reading.NotRead.TimedOut, pending = Reading.NotRead.TimedOut, permanent = Reading.NotRead.TimedOut)
            .copy(vin = Reading.NotRead.NoData, readiness = Reading.NotRead.Garbled)
        val gti = car("GTI").copy(scans = listOf(Scan(at, nothing)))
        val snapshot = carSnapshot(Garage(cars = listOf(gti), selected = SelectedCar.Own(gti.id)), at, Units.UsCustomary) as CarSnapshot.Scanned
        assertEquals(
            listOf(
                "VIN (the car's computer did not answer that request; it may not support it)",
                "stored codes, pending codes, permanent codes (timed out)",
                "readiness monitors (garbled reply)",
            ),
            snapshot.notRead,
        )
    }

    @Test
    fun aScanThatReadNoKindOfCodeGivesOttoNoCodeListAtAll() {
        val unread = reads(stored = Reading.NotRead.NoData, pending = Reading.NotRead.TimedOut, permanent = Reading.NotRead.NoData)
        val gti = car("GTI").copy(scans = listOf(Scan(at, unread)))
        assertNull((carSnapshot(Garage(cars = listOf(gti), selected = SelectedCar.Own(gti.id)), at, Units.UsCustomary) as CarSnapshot.Scanned).codes)
    }

    @Test
    fun aScanThatMissedTheStoredCodesNeverSaysTheCarHasNone() {
        val noStored = reads(stored = Reading.NotRead.TimedOut, pending = codes(), permanent = codes())
        val gti = car("GTI").copy(scans = listOf(Scan(at, noStored)))
        assertNull((carSnapshot(Garage(cars = listOf(gti), selected = SelectedCar.Own(gti.id)), at, Units.UsCustomary) as CarSnapshot.Scanned).codes)
    }

    @Test
    fun aScanThatMissedTheStoredCodesStillGivesThePendingCodeItRead() {
        val noStored = reads(stored = Reading.NotRead.TimedOut, pending = codes("P0301"), permanent = codes())
        val gti = car("GTI").copy(scans = listOf(Scan(at, noStored)))
        assertEquals(listOf("P0301"), (carSnapshot(Garage(cars = listOf(gti), selected = SelectedCar.Own(gti.id)), at, Units.UsCustomary) as CarSnapshot.Scanned).codes?.map { it.code })
    }

    @Test
    fun aScanThatReadOneKindOfCodeGivesOttoWhatItRead() {
        val oneRead = reads(stored = Reading.Read(emptyList()), pending = Reading.NotRead.TimedOut, permanent = Reading.NotRead.NoData)
        val gti = car("GTI").copy(scans = listOf(Scan(at, oneRead)))
        assertEquals(emptyList(), (carSnapshot(Garage(cars = listOf(gti), selected = SelectedCar.Own(gti.id)), at, Units.UsCustomary) as CarSnapshot.Scanned).codes)
    }

    @Test
    fun ottoGetsTheCarsMaintenanceLogAndOnlyTheQuickCheckItemsStillToAsk() {
        val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.About(3, at - 1.days), Miles(61_000), EntrySource.Call)
        val garage = Garage(cars = listOf(car("GTI")), selected = SelectedCar.Own(CarId("GTI")))
            .logService(CarId("GTI"), oil, at, TimeZone.UTC)
            .serviceNotKnown(CarId("GTI"), ServiceItem.BrakePads, at - 2.days)
        val setup = (carSnapshot(garage, at, Units.UsCustomary) as CarSnapshot.NotScanned).setup
        assertEquals(listOf(oil), setup.log)
        assertEquals(listOf(ServiceItem.TireRotation), setup.quickCheck)
    }

    @Test
    fun ottoKnowsWhenTheCarsVinIsWaitingForItsDecode() {
        val vin = Vin.parse("19XFC2F59GE000002")!!
        val waiting = Garage(cars = listOf(car("GTI").copy(vin = vin)), selected = SelectedCar.Own(CarId("GTI")))
        assertEquals(true, (carSnapshot(waiting, at, Units.UsCustomary) as CarSnapshot.NotScanned).setup.vinDecodePending)
        val decoded = waiting.copy(cars = waiting.cars.map { it.copy(decode = VinDecode.UnknownVin) })
        assertEquals(false, (carSnapshot(decoded, at, Units.UsCustomary) as CarSnapshot.NotScanned).setup.vinDecodePending)
    }

    private val catalystFrame = FreezeFrame.Stored(
        DtcCode.parse("P0420")!!,
        mapOf(
            LivePid.CoolantTemperature to Reading.Read(90.0),
            LivePid.EngineLoad to Reading.Read(40.0),
            LivePid.FuelLevel to Reading.NotRead.NotAsked,
            LivePid.VehicleSpeed to Reading.Read(100.0),
            LivePid.EngineSpeed to Reading.Read(2150.0),
        ),
        OxygenSensorLayout.Unknown,
    )

    private fun savedFrame(
        units: Units,
        frame: Reading<FreezeFrame>? = Reading.Read(catalystFrame),
        latestStored: Reading<List<DtcCode>> = codes("P0420"),
    ): SavedFrame? {
        val read = Scan(at - 2.days, reads(stored = codes("P0420")).copy(freezeFrame = frame))
        val gti = car("GTI").copy(scans = listOf(read, Scan(at, reads(stored = latestStored))))
        return (carSnapshot(Garage(cars = listOf(gti), selected = SelectedCar.Own(gti.id)), at, units) as CarSnapshot.Scanned).savedFrame
    }

    private fun SavedFrame.shown() = frame.values.map { Triple(it.name, it.unit, it.measured) }

    @Test
    fun ottoGetsTheNewestSavedFrameWithTheTimeOfTheScanThatReadIt() {
        val saved = assertNotNull(savedFrame(Units.Metric))
        assertEquals(at - 2.days, saved.readAt)
        assertEquals("P0420", saved.frame.code)
        assertEquals("Catalyst System Efficiency Below Threshold Bank 1", saved.frame.meaning)
    }

    @Test
    fun aSavedFrameGivesWhatTheEngineWasDoingFirstInThePhonesUnits() {
        assertEquals(
            listOf(
                Triple("engine speed", "rpm", Measured.Value(2150.0)),
                Triple("vehicle speed", "km/h", Measured.Value(100.0)),
                Triple("engine load", "%", Measured.Value(40.0)),
                Triple("coolant temperature", "°C", Measured.Value(90.0)),
                Triple("fuel level", "%", Measured.Failed("not asked")),
            ),
            assertNotNull(savedFrame(Units.Metric)).shown(),
        )
        val us = assertNotNull(savedFrame(Units.UsCustomary)).frame.values.associateBy(FrameValue::name)
        assertEquals("mph", us.getValue("vehicle speed").unit)
        assertEquals(62.1, (us.getValue("vehicle speed").measured as Measured.Value).value, 0.1)
        assertEquals(Triple("coolant temperature", "°F", Measured.Value(194.0)), us.getValue("coolant temperature").let { Triple(it.name, it.unit, it.measured) })
    }

    @Test
    fun aCarWithNoSavedFrameGivesOttoNone() {
        assertNull(savedFrame(Units.UsCustomary, frame = null))
        assertNull(savedFrame(Units.UsCustomary, frame = Reading.NotRead.TimedOut))
    }

    @Test
    fun aFrameWhoseCodeTheLatestScanNoLongerHasIsMarkedGone() {
        assertEquals(false, assertNotNull(savedFrame(Units.UsCustomary)).codeGone)
        assertEquals(true, assertNotNull(savedFrame(Units.UsCustomary, latestStored = codes())).codeGone)
        assertEquals(true, assertNotNull(savedFrame(Units.UsCustomary, latestStored = codes("P0171"))).codeGone)
    }

    @Test
    fun aFrameIsNotMarkedGoneWhenTheLatestScanCouldNotReadTheStoredCodes() {
        assertEquals(false, assertNotNull(savedFrame(Units.UsCustomary, latestStored = Reading.NotRead.TimedOut)).codeGone)
    }
}
