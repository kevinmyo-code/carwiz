package app.otto.ui

import app.otto.garage.BuildSheet
import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.garage.SheetCheck
import app.otto.garage.TypedVin
import app.otto.garage.VinDecode
import app.otto.garage.deleteService
import app.otto.garage.editService
import app.otto.garage.logService
import app.otto.model.Build
import app.otto.model.Cab
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Drive
import app.otto.model.Engine
import app.otto.model.EngineForm
import app.otto.model.FactoryOption
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.Plant
import app.otto.model.ServiceEntry
import app.otto.model.Vin
import app.otto.obd.CarOdometer
import app.otto.obd.CarScan
import app.otto.obd.CodeMeaning
import app.otto.obd.CodeMeanings
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Readiness
import app.otto.obd.Reading
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.TimeZone

val corollaVin = Vin.parse("2T1BURHE0JC000001")!!

fun codes(vararg text: String): Reading<List<DtcCode>> = Reading.Read(text.map { DtcCode.parse(it)!! })

fun meaning(code: String) = (CodeMeanings.of(DtcCode.parse(code)!!, null) as CodeMeaning.Known).text

fun reads(
    stored: Reading<List<DtcCode>> = codes(),
    pending: Reading<List<DtcCode>> = codes(),
    permanent: Reading<List<DtcCode>> = codes(),
    engineLight: Boolean = false,
) = CarScan(
    vin = Reading.Read(corollaVin),
    stored = stored,
    pending = pending,
    permanent = permanent,
    readiness = Reading.Read(
        Readiness(engineLight, 0, mapOf(Monitor.Catalyst to MonitorState.Complete, Monitor.EvaporativeSystem to MonitorState.Incomplete)),
    ),
    odometer = Reading.Read(CarOdometer.NotSupported),
)

fun justCleared() = reads().copy(
    readiness = Reading.Read(
        Readiness(checkEngineLightOn = false, 0, Monitor.entries.take(7).mapIndexed { at, monitor -> monitor to if (at < 3) MonitorState.Complete else MonitorState.Incomplete }.toMap()),
    ),
)

fun car(name: String, vararg scans: CarScan) = SavedCar(
    CarId(name),
    name,
    null,
    scans.mapIndexed { index, it -> Scan(Clock.System.now() - (scans.size - index).days, it) },
)

fun Garage.logService(id: CarId, entry: ServiceEntry): Garage = logService(id, entry, Clock.System.now(), TimeZone.UTC)

fun Garage.editService(id: CarId, was: ServiceEntry, entry: ServiceEntry): Garage = editService(id, was, entry, Clock.System.now(), TimeZone.UTC)

fun Garage.deleteService(id: CarId, was: ServiceEntry): Garage = deleteService(id, was, Clock.System.now(), TimeZone.UTC)

val factoryBuild = Build(drive = Drive.FourWheel, plant = Plant("Dearborn", "Michigan", "United States"), horsepower = 365, cab = Cab.Crew, engineForm = EngineForm.V)

private val truckVin = Vin.parse("1FTEW1EG0GZ000000")!!

fun builtTruck(build: Build = factoryBuild) = car("Weekend truck", reads().copy(vin = Reading.Read(truckVin))).drivenTo(148_210).copy(
    vin = truckVin,
    decode = VinDecode.Decoded(CarDetails("Ford", "F-150", 2016, Engine.Combustion(3.5, 6), Fuel.Gasoline, build), warnings = emptySet()),
)

val bmwSheet = BuildSheet(
    listOf(
        "205" to "Automatic gearbox",
        "2TB" to "Sport automatic transmission with shift paddles",
        "248" to "Heated steering wheel",
        "403" to "Glass roof, electrical",
        "676" to "Hi-fi speakers",
        null to "Tow package",
    ).map { (code, name) -> FactoryOption.of(code, name)!! },
    givenAt = Clock.System.now(),
)

val noVinTyped = VinActions({ TypedVin.Empty }, {})

val noSheetGiven = BuildSheetActions(synced = false, check = { SheetCheck.NoOptions }, onSave = {}, onRemove = {})

fun SavedCar.drivenTo(miles: Int) = copy(odometers = OdometerReadings.of(OdometerReading(Miles(miles), Clock.System.now(), OdometerSource.Car)))

val leanCode = DtcCode.parse("P0171")!!

fun leanFrame(vararg values: Pair<LivePid, Reading<Double>>) = FreezeFrame.Stored(leanCode, values.toMap(), OxygenSensorLayout.Unknown)

val idlingLeanFrame = leanFrame(
    LivePid.LongTermFuelTrimBank1 to Reading.Read(14.1),
    LivePid.ShortTermFuelTrimBank1 to Reading.Read(6.3),
    LivePid.CoolantTemperature to Reading.Read(88.0),
    LivePid.EngineSpeed to Reading.Read(780.0),
    LivePid.EngineLoad to Reading.Read(19.0),
    LivePid.MassAirFlow to Reading.Read(0.5),
    LivePid.VehicleSpeed to Reading.Read(0.0),
    LivePid.ThrottlePosition to Reading.NotRead.NoData,
    LivePid.ControlModuleVoltage to Reading.Read(14.1),
)

fun CarScan.saving(frame: FreezeFrame) = copy(freezeFrame = Reading.Read(frame))
