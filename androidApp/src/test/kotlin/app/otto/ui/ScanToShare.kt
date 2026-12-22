package app.otto.ui

import app.otto.garage.Diagnosis
import app.otto.garage.DiagnosisState
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.RepairKind
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import app.otto.obd.Readiness
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

private val scannedAt = Instant.parse("2026-12-22T15:14:00Z")
private val misfire = DtcCode.parse("P0301")!!

private val misfireFrame = FreezeFrame.Stored(
    misfire,
    mapOf(
        LivePid.LongTermFuelTrimBank1 to Reading.Read(11.7),
        LivePid.ShortTermFuelTrimBank1 to Reading.Read(4.7),
        LivePid.CoolantTemperature to Reading.Read(91.0),
        LivePid.EngineSpeed to Reading.Read(1_840.0),
        LivePid.EngineLoad to Reading.Read(62.4),
        LivePid.MassAirFlow to Reading.Read(18.6),
        LivePid.VehicleSpeed to Reading.Read(72.0),
        LivePid.IntakeAirTemperature to Reading.NotRead.TimedOut,
    ),
    OxygenSensorLayout.Unknown,
)

private val monitors = mapOf(
    Monitor.Misfire to MonitorState.Complete,
    Monitor.FuelSystem to MonitorState.Complete,
    Monitor.Components to MonitorState.Complete,
    Monitor.Catalyst to MonitorState.Incomplete,
    Monitor.EvaporativeSystem to MonitorState.Incomplete,
    Monitor.OxygenSensor to MonitorState.Complete,
    Monitor.OxygenSensorHeater to MonitorState.Complete,
)

val scanToShare = SavedCar(
    CarId("corolla"),
    "Daily driver",
    corollaVin,
    listOf(
        Scan(
            scannedAt,
            reads(stored = codes("P0301"), pending = codes("P0171"), permanent = codes("P0301")).copy(
                readiness = Reading.Read(Readiness(checkEngineLightOn = true, storedCodeCount = 1, monitors)),
                freezeFrame = Reading.Read(misfireFrame),
            ),
        ),
    ),
    odometers = OdometerReadings.of(OdometerReading(Miles(93_342), scannedAt, OdometerSource.Car)),
    told = CarDetails("Toyota", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline),
    diagnoses = listOf(Diagnosis(scannedAt - 1.days, null, setOf(misfire), listOf(RepairKind.IgnitionCoil, RepairKind.SparkPlugs), DiagnosisState.Open)),
)
