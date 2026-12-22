package app.otto.garage

import app.otto.model.AnsweredBy
import app.otto.model.BodyStyle
import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.DoneBy
import app.otto.model.DoneWhen
import app.otto.model.Drive
import app.otto.model.DriverAnswer
import app.otto.model.Engine
import app.otto.model.EntryDetails
import app.otto.model.EntryNote
import app.otto.model.EntrySource
import app.otto.model.FactoryOption
import app.otto.model.Fuel
import app.otto.model.Gearbox
import app.otto.model.Induction
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Symptom
import app.otto.model.Transmission
import app.otto.obd.BmwCode
import app.otto.obd.BmwFault
import app.otto.obd.BmwFaultService
import app.otto.obd.BmwFaults
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

fun ms(millis: Long): Instant = Instant.fromEpochMilliseconds(millis)

fun dtc(text: String): DtcCode = DtcCode.parse(text)!!

fun told(miles: Int, millis: Long) = OdometerReading(Miles(miles), ms(millis), OdometerSource.Told)

fun carRead(miles: Int, millis: Long) = OdometerReading(Miles(miles), ms(millis), OdometerSource.Car)

val fullTold = CarDetails(
    "Honda",
    "Civic",
    2016,
    Engine.Combustion(1.5, 4, "L15B7", Induction.Turbocharged, "Earth Dreams"),
    Fuel.Gasoline,
    Build("EX-T", "10th", BodyStyle.Sedan, Drive.FrontWheel, Transmission(Gearbox.Cvt, 7)),
)

val oilOnADay = ServiceEntry(
    ServiceWork.Listed(ServiceItem.OilChange),
    DoneWhen.On(LocalDate(2026, 3, 20)),
    Miles(58_000),
    EntrySource.Call,
    EntryDetails(Money.ofCents(4_999), DoneBy.of("Joe's \"Garage\""), EntryNote.of("0W-20, é")),
)

val wipersAWhileAgo = ServiceEntry(ServiceWork.Described.of("New wipers")!!, DoneWhen.About(2, ms(1_700_000_000_123)), null, EntrySource.App)

val fullScan = Scan(
    ms(1_700_000_000_123),
    carScan(
        vin = civicVin,
        stored = codes("P0171"),
        pending = Reading.NotRead.TimedOut,
        permanent = Reading.NotRead.AdapterError("CAN ERROR"),
        readiness = readiness(true, Monitor.Misfire to MonitorState.Complete),
        odometer = kilometres(93_341.5),
    ).copy(
        freezeFrame = Reading.Read(
            FreezeFrame.Stored(dtc("P0171"), mapOf(LivePid.EngineLoad to Reading.Read(42.5), LivePid.VehicleSpeed to Reading.NotRead.NoData), OxygenSensorLayout.TwoBanksOfFour),
        ),
        bmwEngine = Reading.Read(BmwFaults.Read(BmwFaultService.Uds, listOf(BmwFault(BmwCode.parse("2D5A")!!, 47)))),
    ),
)

val bareScan = Scan(
    ms(1_700_000_100_000),
    carScan(null, Reading.NotRead.NoData, Reading.NotRead.NoData, Reading.NotRead.NoData, Reading.NotRead.NoData, odometer = null),
)

val clearThatCameBack = CodeClear(ms(1_700_000_200_000), listOf(dtc("P0171")), ClearEnd.CameBack(listOf(dtc("P0171"))), Miles(58_010))

val openDiagnosis = Diagnosis(ms(1_700_000_300_000), null, setOf(dtc("P0302")), listOf(RepairKind.IgnitionCoil), DiagnosisState.Open)

val oilFix = Fix(FixSource.Logged(wipersAWhileAgo), RepairKind.VacuumLeak)

val failedDiagnosis = Diagnosis(
    ms(1_700_000_250_000),
    Miles(58_020),
    setOf(dtc("P0171"), dtc("P0174")),
    listOf(RepairKind.VacuumLeak, RepairKind.MafSensor),
    DiagnosisState.Failed(oilFix, ms(1_700_900_000_000), setOf(dtc("P0171")), FixProof.Scan),
    upload = OutcomeCopy.Due("outcome-1"),
)

val answeredLeak = Diagnosis(
    ms(1_700_000_260_000),
    null,
    emptySet(),
    listOf(RepairKind.OilPanGasket),
    DiagnosisState.Fixed(
        Fix(FixSource.Told(ms(1_700_000_270_000)), RepairKind.OilPanGasket),
        DriverAnswer(RepairWorked.NotSure, ms(1_700_000_280_000), AnsweredBy.Tap),
        asks = listOf(ms(1_700_000_270_001), ms(1_700_000_270_002)),
    ),
    Symptom.Leak,
)

val civicSheet = BuildSheet(
    listOf(FactoryOption.of("688", "Harman Kardon")!!, FactoryOption.of(null, "18\" wheels, é")!!),
    ms(1_700_000_400_000),
    civicVin,
)

val wholeCivic = SavedCar(
    CarId("civic"),
    "Dad's Civic",
    civicVin,
    scans = listOf(fullScan, bareScan),
    odometers = OdometerReadings.saved(told(58_000, 1_700_000_000_000), carRead(12_000, 1_700_000_000_123), conflictConfirmed = true),
    told = fullTold,
    notKnown = mapOf(CriticalDetail.Odometer to ms(1_700_000_000_124)),
    maintenance = MaintenanceLog(
        entries = listOf(oilOnADay, wipersAWhileAgo, oilOnADay),
        notKnown = mapOf(ServiceItem.BrakePads to ms(1_700_000_000_002)),
        offeredAt = ms(1_700_000_000_003),
        intervals = mapOf(ServiceItem.OilChange to ServiceInterval.of(Miles(3_000), 3)!!),
    ),
    clears = listOf(clearThatCameBack),
    diagnoses = listOf(failedDiagnosis, answeredLeak, openDiagnosis),
    buildSheet = civicSheet,
)

val bareCar = SavedCar(CarId("bare"), "New car", null, emptyList())

val carOttoNamed = SavedCar(
    CarId("tesla"),
    "Tesla Model 3",
    null,
    emptyList(),
    told = CarDetails("Tesla", "Model 3", null, Engine.ElectricMotor, null),
    notKnown = mapOf(CriticalDetail.Year to ms(1_700_000_000_005)),
    nameByOtto = true,
)

val wholeGarage = Garage(listOf(wholeCivic, bareCar, carOttoNamed), SelectedCar.Own(CarId("civic")), introduced = true)
