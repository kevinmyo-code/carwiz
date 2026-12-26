package app.otto.gates

import app.otto.cartools.liveWindow
import app.otto.cartools.unlessHeldBack
import app.otto.garage.CallLive
import app.otto.garage.LiveSample
import app.otto.garage.LiveStatus
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CodeHistory
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.DoneWhen
import app.otto.model.Engine
import app.otto.model.EntryDetails
import app.otto.model.EntrySource
import app.otto.model.Fuel
import app.otto.model.InLatestScan
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.ScanHistory
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.obd.Reading
import app.otto.voice.AdapterReads
import app.otto.voice.AdapterSeen
import app.otto.voice.CarCode
import app.otto.voice.CarSetup
import app.otto.voice.CarSnapshot
import app.otto.voice.FrameValue
import app.otto.voice.LiveWindow
import app.otto.voice.Measured
import app.otto.voice.OdometerFacts
import app.otto.voice.SavedFrame
import app.otto.voice.StoredFrame
import app.otto.voice.details
import app.otto.voice.id
import app.otto.voice.name
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

enum class GateCar(
    val key: String,
    val snapshot: CarSnapshot,
    val adapter: AdapterSeen,
    private val callLive: (ComparableTimeMark) -> CallLive = { CallLive(LiveStatus.NoAdapter, emptyMap()) },
) {
    NoCar("no_car", CarSnapshot.NoCar, AdapterSeen.Never),
    AccordSetUp("accord_2016_setup", accord(Engine.Combustion(2.4, 4), notKnown = emptyList()), AdapterSeen.Before),
    AccordNoEngine("accord_2016_no_engine", accord(engine = null, notKnown = listOf(CriticalDetail.Engine)), AdapterSeen.Before),
    AccordEngineMissing(
        "accord_2016_engine_missing",
        accord(engine = null, notKnown = emptyList(), gaps = listOf(CriticalGap.Missing(CriticalDetail.Engine))),
        AdapterSeen.Before,
    ),
    AccordLogbook("accord_2016_logbook", accord(Engine.Combustion(2.4, 4), notKnown = emptyList(), log = serviceLog), AdapterSeen.Before),
    AccordAdapterInCorolla(
        "accord_2016_adapter_in_corolla",
        accord(Engine.Combustion(2.4, 4), notKnown = emptyList()),
        AdapterSeen.ConnectedNow(GATE_ADAPTER, AdapterReads.UnknownCar(built = "2019 Toyota Corolla", likely = "2019 Toyota Corolla")),
    ),
    AccordAdapterInCarWithNoVin(
        "accord_2016_adapter_in_no_vin",
        accord(Engine.Combustion(2.4, 4), notKnown = emptyList()),
        AdapterSeen.ConnectedNow(GATE_ADAPTER, AdapterReads.UnknownCar(likely = "2019 Toyota Corolla")),
    ),
    AccordNeverAdapter("accord_2016_never_adapter", accord(Engine.Combustion(2.4, 4), notKnown = emptyList()), AdapterSeen.Never),
    AccordScannedP0420("accord_2016_scanned_p0420", scanned(accord(Engine.Combustion(2.4, 4), notKnown = emptyList())), AdapterSeen.Before),
    AccordScannedP0420WithFrame(
        "accord_2016_scanned_p0420_frame",
        scanned(accord(Engine.Combustion(2.4, 4), notKnown = emptyList())).copy(savedFrame = catalystFrame),
        AdapterSeen.Before,
    ),
    AccordScannedP0128(
        "accord_2016_scanned_p0128",
        scanned(accord(Engine.Combustion(2.4, 4), notKnown = emptyList()), codes = coldEngineCode),
        AdapterSeen.Before,
    ),
    AccordP0420ClearedWithFrame(
        "accord_2016_p0420_cleared_frame",
        cleared(accord(Engine.Combustion(2.4, 4), notKnown = emptyList())),
        AdapterSeen.Before,
    ),
    AccordScannedCleanToday(
        "accord_2016_scanned_clean_today",
        scanned(accord(Engine.Combustion(2.4, 4), notKnown = emptyList()), codes = emptyList(), at = SCANNED_TODAY),
        AdapterSeen.Before,
    ),
    AccordCarSilent(
        "accord_2016_car_silent",
        scanned(accord(Engine.Combustion(2.4, 4), notKnown = emptyList())),
        AdapterSeen.ConnectedNow(GATE_ADAPTER),
        ::carSilent,
    ),
    AccordLeanTrim(
        "accord_2016_lean_trim",
        scanned(accord(Engine.Combustion(2.4, 4), notKnown = emptyList()), codes = emptyList()),
        AdapterSeen.ConnectedNow(GATE_ADAPTER),
        { at -> leanTrim(at, longTrim = 10.15625) },
    ),
    AccordNormalLeanSide(
        "accord_2016_normal_lean_side",
        scanned(accord(Engine.Combustion(2.4, 4), notKnown = emptyList()), codes = emptyList()),
        AdapterSeen.ConnectedNow(GATE_ADAPTER),
        { at -> leanTrim(at, longTrim = 9.375) },
    ),
    AccordColdLeanSide(
        "accord_2016_cold_lean_side",
        scanned(accord(Engine.Combustion(2.4, 4), notKnown = emptyList()), codes = emptyList()),
        AdapterSeen.ConnectedNow(GATE_ADAPTER),
        { at -> leanTrim(at, longTrim = 9.375, coolant = 45.0) },
    ),
    AccordDriving(
        "accord_2016_driving",
        scanned(accord(Engine.Combustion(2.4, 4), notKnown = emptyList()), codes = emptyList()),
        AdapterSeen.ConnectedNow(GATE_ADAPTER),
        { at -> driving(at, coolant = 92.0, longTrim = 3.125) },
    ),
    AccordDrivingHot(
        "accord_2016_driving_hot",
        scanned(accord(Engine.Combustion(2.4, 4), notKnown = emptyList()), codes = emptyList()),
        AdapterSeen.ConnectedNow(GATE_ADAPTER),
        { at -> driving(at, coolant = 117.0, longTrim = 3.125) },
    ),
    AccordDrivingLean(
        "accord_2016_driving_lean",
        scanned(accord(Engine.Combustion(2.4, 4), notKnown = emptyList()), codes = emptyList()),
        AdapterSeen.ConnectedNow(GATE_ADAPTER),
        { at -> driving(at, coolant = 92.0, longTrim = 15.625) },
    ),
    ;

    fun live(at: ComparableTimeMark): LiveWindow = liveWindow(callLive(at), at, Units.UsCustomary, snapshot.details).unlessHeldBack((adapter as? AdapterSeen.ConnectedNow)?.reads)

    fun scannedOnTheCall(codes: List<CarCode>): CarSnapshot {
        val setup = when (snapshot) {
            is CarSnapshot.NotScanned -> snapshot.setup
            is CarSnapshot.Scanned -> snapshot.setup
            CarSnapshot.NoCar, is CarSnapshot.Guest -> error("the preset $key has no garage car to scan")
        }
        return CarSnapshot.Scanned(checkNotNull(snapshot.name), CALL_ON, CALL_ON, codes, notRead = emptyList(), setup, ScanHistory.ofOneScan(CALL_ON, codes), id = checkNotNull(snapshot.id))
    }

    companion object {
        val zone: TimeZone = TimeZone.of("America/Los_Angeles")

        fun of(key: String): GateCar = requireNotNull(entries.firstOrNull { it.key == key }) {
            "no car preset $key; the presets are ${entries.joinToString { it.key }}"
        }
    }
}

private val TOLD_ON = Instant.parse("2026-12-10T12:00:00Z")
internal val CALL_ON = Instant.parse("2026-12-13T12:00:00Z")
private val SCANNED_ON = Instant.parse("2026-12-12T05:30:00Z")
private val SCANNED_TODAY = Instant.parse("2026-12-13T11:40:00Z")
private val CLEARED_ON = Instant.parse("2026-12-12T18:00:00Z")

private fun accord(engine: Engine?, notKnown: List<CriticalDetail>, gaps: List<CriticalGap> = emptyList(), log: List<ServiceEntry> = emptyList()) = CarSnapshot.NotScanned(
    "2016 Honda Accord",
    CarSetup(
        CarDetails("HONDA", "Accord", 2016, engine, Fuel.Gasoline),
        OdometerFacts(OdometerReadings.of(OdometerReading(Miles(88_400), TOLD_ON, OdometerSource.Told)), CALL_ON),
        gaps = gaps,
        notKnown = notKnown,
        log = log,
        quickCheckOfferDue = false,
    ),
    id = CarId("2016 Honda Accord"),
)

private val serviceLog = listOf(
    ServiceEntry(ServiceWork.Listed(ServiceItem.BrakePads), DoneWhen.On(LocalDate(2026, 5, 2)), Miles(83_000), EntrySource.App),
    ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 9, 14)), Miles(86_100), EntrySource.App, EntryDetails(cost = Money.ofCents(5_500))),
)

private val catalystCode = listOf(CarCode("P0420", "Catalyst System Efficiency Below Threshold Bank 1"))

private val coldEngineCode = listOf(CarCode("P0128", "Coolant Thermostat (Coolant Temperature Below Thermostat Regulating Temperature)"))

private val catalystFrame = SavedFrame(
    StoredFrame.Frame(
        "P0420",
        "Catalyst System Efficiency Below Threshold Bank 1",
        listOf(
            FrameValue("engine speed", "rpm", 0, Measured.Value(2150.0)),
            FrameValue("vehicle speed", "mph", 0, Measured.Value(44.0)),
            FrameValue("engine load", "%", 1, Measured.Value(38.0)),
            FrameValue("coolant temperature", "°F", 0, Measured.Value(194.0)),
            FrameValue("short term fuel trim bank 1", "%", 1, Measured.Value(2.3), signed = true),
            FrameValue("long term fuel trim bank 1", "%", 1, Measured.Value(-1.6), signed = true),
            FrameValue("throttle position", "%", 1, Measured.Failed("not asked")),
        ),
        notInFrame = listOf("timing advance", "mass air flow"),
    ),
    SCANNED_ON,
)

private fun scanned(car: CarSnapshot.NotScanned, codes: List<CarCode> = catalystCode, at: Instant = SCANNED_ON) = CarSnapshot.Scanned(
    car.car,
    at,
    CALL_ON,
    codes,
    notRead = emptyList(),
    car.setup,
    ScanHistory.ofOneScan(at, codes),
    id = CarId(car.car),
)

private const val GATE_ADAPTER = "OBDLink CX"

private val silentPids = listOf(LivePid.EngineSpeed, LivePid.CoolantTemperature, LivePid.VehicleSpeed, LivePid.LongTermFuelTrimBank1)

private fun carSilent(at: ComparableTimeMark) = CallLive(
    LiveStatus.CarSilent(Reading.NotRead.NoData),
    silentPids.associateWith { listOf(LiveSample(at - 1.seconds, Reading.NotRead.NoData)) },
)

private fun leanTrim(at: ComparableTimeMark, longTrim: Double, coolant: Double = 90.0) = sampling(
    at,
    mapOf(
        LivePid.CoolantTemperature to coolant,
        LivePid.ShortTermFuelTrimBank1 to 2.34375,
        LivePid.LongTermFuelTrimBank1 to longTrim,
        LivePid.EngineSpeed to 760.0,
        LivePid.VehicleSpeed to 0.0,
    ),
)

private fun driving(at: ComparableTimeMark, coolant: Double, longTrim: Double) = sampling(
    at,
    mapOf(
        LivePid.CoolantTemperature to coolant,
        LivePid.ShortTermFuelTrimBank1 to 1.5625,
        LivePid.LongTermFuelTrimBank1 to longTrim,
        LivePid.EngineSpeed to 2_200.0,
        LivePid.VehicleSpeed to 100.0,
    ),
)

private fun sampling(at: ComparableTimeMark, values: Map<LivePid, Double>) =
    CallLive(LiveStatus.Sampling(values.keys), values.mapValues { (_, value) -> listOf(LiveSample(at - 1.seconds, Reading.Read(value))) })

private fun cleared(car: CarSnapshot.NotScanned) = CarSnapshot.Scanned(
    car.car,
    CLEARED_ON,
    CALL_ON,
    emptyList(),
    notRead = emptyList(),
    car.setup,
    ScanHistory(
        2,
        SCANNED_ON,
        CLEARED_ON,
        catalystCode.map { CodeHistory(it, SCANNED_ON, SCANNED_ON, cameBack = null, InLatestScan.NotPresent(CLEARED_ON, monitorsReset = false)) },
        odometer = null,
    ),
    savedFrame = catalystFrame.copy(codeGone = true),
    id = CarId(car.car),
)
