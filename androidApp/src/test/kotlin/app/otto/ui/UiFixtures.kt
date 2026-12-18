package app.otto.ui

import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.Vin
import app.otto.obd.CarOdometer
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Readiness
import app.otto.obd.Reading
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

val corollaVin = Vin.parse("2T1BURHE0JC000001")!!

fun codes(vararg text: String): Reading<List<DtcCode>> = Reading.Read(text.map { DtcCode.parse(it)!! })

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

fun car(name: String, vararg scans: CarScan) = SavedCar(
    CarId(name),
    name,
    null,
    scans.mapIndexed { index, it -> Scan(Clock.System.now() - (scans.size - index).days, it) },
)

fun SavedCar.drivenTo(miles: Int) = copy(odometers = OdometerReadings.of(OdometerReading(Miles(miles), Clock.System.now(), OdometerSource.Car)))
