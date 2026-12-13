package app.otto.garage

import app.otto.model.Vin
import app.otto.obd.AdapterProfile
import app.otto.obd.AdapterSetting
import app.otto.obd.CarOdometer
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Readiness
import app.otto.obd.Reading
import app.otto.obd.SettingReply
import kotlin.time.Instant

val corollaVin = Vin.parse("2T1BURHE0JC000001")!!
val civicVin = Vin.parse("19XFC2F59GE000002")!!

fun at(epochSeconds: Long): Instant = Instant.fromEpochSeconds(epochSeconds)

fun codes(vararg text: String): Reading<List<DtcCode>> = Reading.Read(text.map { DtcCode.parse(it)!! })

fun readiness(engineLight: Boolean = false, vararg monitors: Pair<Monitor, MonitorState>): Reading<Readiness> =
    Reading.Read(Readiness(engineLight, 0, monitors.toMap()))

fun carScan(
    vin: Vin? = null,
    stored: Reading<List<DtcCode>> = codes(),
    pending: Reading<List<DtcCode>> = codes(),
    permanent: Reading<List<DtcCode>> = codes(),
    readiness: Reading<Readiness> = readiness(),
    odometer: Reading<CarOdometer>? = Reading.Read(CarOdometer.NotSupported),
) = CarScan(vin?.let { Reading.Read(it) } ?: Reading.NotRead.NoData, stored, pending, permanent, readiness, odometer)

fun kilometres(value: Double): Reading<CarOdometer> = Reading.Read(CarOdometer.Kilometres(value))

fun scan(epochSeconds: Long, reads: CarScan = carScan()) = Scan(at(epochSeconds), reads)

val cloneProfile = AdapterProfile(
    identity = "ELM327 v2.1",
    stnIdentity = null,
    replies = AdapterSetting.entries.associateWith { SettingReply.Accepted } +
        mapOf(AdapterSetting.LinefeedsOff to SettingReply.Rejected, AdapterSetting.LongerCarWait to SettingReply.Unclear),
)
