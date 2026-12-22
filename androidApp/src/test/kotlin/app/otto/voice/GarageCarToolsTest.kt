package app.otto.voice

import app.otto.cartools.GarageCarTools
import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.garage.LiveSample
import app.otto.garage.LiveStatus
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import app.otto.voice.demo.NoOwnCars
import app.otto.voicetest.checkup
import app.otto.voicetest.nothingMissing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TestTimeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class GarageCarToolsTest {
    private val time = TestTimeSource()
    private val callStart = time.markNow()

    init {
        time += 10.seconds
    }

    private fun tools(live: CallLive, car: () -> CarSnapshot = { CarSnapshot.NoCar }, units: Units = Units.UsCustomary) =
        GarageCarTools(car, { AdapterSeen.Never }, MutableStateFlow(live), NoDetailsBook, NoMaintenance, NoAdapterSetup, NoPortLocations, { units }, time, frame = { CallRead.NoAdapter }, tests = { _, _ -> CallRead.NoAdapter }, now = { Instant.DISTANT_PAST }, { TimeZone.UTC }, ownCar = { car().id }, clearing = NoCodeClears, history = NoDriveHistory, ownCars = NoOwnCars, checkup = checkup())

    private fun second(s: Int) = callStart + s.seconds

    @Test
    fun theCardOwnerReadsTheOwnCarIdWithoutBuildingASnapshot() {
        val tools = GarageCarTools(
            { error("the card owner must not build a car snapshot") },
            { AdapterSeen.Never },
            MutableStateFlow(CallLive.Off),
            NoDetailsBook,
            NoMaintenance,
            NoAdapterSetup,
            NoPortLocations,
            { Units.UsCustomary },
            time,
            frame = { CallRead.NoAdapter },
            tests = { _, _ -> CallRead.NoAdapter },
            now = { Instant.DISTANT_PAST },
            { TimeZone.UTC },
            ownCar = { CarId("accord") },
            clearing = NoCodeClears,
            history = NoDriveHistory,
            ownCars = NoOwnCars,
            checkup = checkup(),
        )
        assertEquals(CardOwner.Own(CarId("accord")), tools.cardOwner())
    }

    @Test
    fun ottoSeesTheSelectedCarAsTheGarageChangesIt() {
        var garageCar: CarSnapshot = CarSnapshot.NoCar
        val tools = tools(CallLive.Off, { garageCar })
        garageCar = CarSnapshot.NotScanned("GTI", nothingMissing, id = CarId("GTI"))
        assertEquals(CarSnapshot.NotScanned("GTI", nothingMissing, id = CarId("GTI")), tools.car())
    }

    @Test
    fun anOilLeakOnAnN52GetsItsCheckedSpotsAndTheirGuides() = runTest {
        val n52 = nothingMissing.copy(details = CarDetails("BMW", "328i", 2008, Engine.Combustion(3.0, 6), Fuel.Gasoline))
        val said = tools(CallLive.Off, { CarSnapshot.NotScanned("328i", n52, id = CarId("328i")) })
            .run(ModelEvent.ToolCall("check_fluid_leak", mapOf("fluid" to "engine_oil")), KnownIssues(NoKnowledge)).told
        assertEquals(
            listOf("Guide: n52-valve-cover-gasket.", "Guide: n52-oil-filter-housing-gasket."),
            said.lines().filter { it.first().isDigit() }.map { it.substring(it.indexOf("Guide:")) },
            said,
        )
    }

    @Test
    fun aToolOttoDoesNotHaveFailsLoudly() = runTest {
        assertFailsWith<IllegalStateException> { tools(CallLive.Off).run(ModelEvent.ToolCall("switch_car", mapOf("name" to "Civic")), KnownIssues(NoKnowledge)) }
    }

    @Test
    fun theRecordedWindowReachesOttoWithLabelsUnitsAndWhatTheCarDoesNotSupport() = runTest {
        val live = CallLive(
            LiveStatus.Sampling(setOf(LivePid.EngineSpeed, LivePid.VehicleSpeed)),
            mapOf(
                LivePid.VehicleSpeed to listOf(LiveSample(second(9), Reading.NotRead.TimedOut)),
                LivePid.EngineSpeed to listOf(LiveSample(second(8), Reading.Read(1726.0))),
            ),
        )
        val answer = LiveBlock.of(tools(live).live()).text
        val lines = answer.lines()
        assertEquals("- engine speed: 1726 rpm, 2 s ago", lines[2])
        assertEquals("- vehicle speed: not read (timed out), 1 s ago", lines[3])
        assertTrue(lines[4].startsWith("Not supported by this car: engine load, coolant temperature, "))
        assertTrue("engine speed," !in lines[4])
    }

    @Test
    fun aSilentCarAndAMissingAdapterAreToldApart() = runTest {
        val silent = tools(CallLive(LiveStatus.CarSilent(Reading.NotRead.NoData), emptyMap())).live().let(LiveBlock::of).text
        assertTrue(silent.contains("The car is not answering live data requests (the adapter answered, but the car's computer did not). The ignition may be off."), silent)
        assertEquals(1, Regex("may be off").findAll(silent).count())
        assertTrue(tools(CallLive(LiveStatus.NoAdapter, emptyMap())).live().let(LiveBlock::of).text.contains("the adapter is not connected"))
        assertTrue(tools(CallLive(LiveStatus.Asking, emptyMap())).live().let(LiveBlock::of).text.contains("Live data is still starting"))
        assertTrue(tools(CallLive(LiveStatus.NothingSupported, emptyMap())).live().let(LiveBlock::of).text.contains("This car reports none of the live values"))
    }

    @Test
    fun oxygenSensorsReachOttoNamedByTheCarsLayout() = runTest {
        val live = CallLive(
            LiveStatus.Sampling(setOf(LivePid.OxygenSensor3)),
            mapOf(LivePid.OxygenSensor3 to listOf(LiveSample(second(9), Reading.Read(0.45)))),
            OxygenSensorLayout.FourBanksOfTwo,
        )
        val answer = LiveBlock.of(tools(live).live()).text
        assertTrue("- oxygen sensor bank 2 sensor 1: 0.45 V, 1 s ago" in answer, answer)
        assertTrue("oxygen sensor bank 1 sensor 3" !in answer, answer)
        assertTrue("oxygen sensor bank 4 sensor 2" in answer.lines().single { it.startsWith("Not supported") }, answer)
    }

    private val drivingWarm = CallLive(
        LiveStatus.Sampling(setOf(LivePid.VehicleSpeed, LivePid.CoolantTemperature, LivePid.IntakeAirTemperature)),
        mapOf(
            LivePid.VehicleSpeed to listOf(LiveSample(second(7), Reading.Read(40.0)), LiveSample(second(9), Reading.Read(50.0))),
            LivePid.CoolantTemperature to listOf(LiveSample(second(8), Reading.Read(90.0))),
            LivePid.IntakeAirTemperature to listOf(LiveSample(second(8), Reading.Read(25.0))),
        ),
    )

    @Test
    fun aUsPhoneHearsSpeedInMilesPerHourAndTemperaturesInFahrenheit() = runTest {
        val answer = LiveBlock.of(tools(drivingWarm, units = Units.UsCustomary).live()).text
        assertTrue("- coolant temperature: 194 °F, 2 s ago" in answer, answer)
        assertTrue("- vehicle speed: 31 mph, 1 s ago" in answer, answer)
        assertTrue("- intake air temperature: 77 °F, 2 s ago" in answer, answer)
    }

    @Test
    fun aPhoneElsewhereHearsSpeedInKilometresPerHourAndTemperaturesInCelsius() = runTest {
        val answer = LiveBlock.of(tools(drivingWarm, units = Units.Metric).live()).text
        assertTrue("- coolant temperature: 90 °C, 2 s ago" in answer, answer)
        assertTrue("- vehicle speed: 50 km/h, 1 s ago" in answer, answer)
        assertTrue("- intake air temperature: 25 °C, 2 s ago" in answer, answer)
    }

    @Test
    fun aSummaryGivesTheLowestAndHighestInThePhonesUnits() = runTest {
        val summarize = ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "10"))
        val us = tools(drivingWarm, units = Units.UsCustomary).run(summarize, KnownIssues(NoKnowledge)).told
        val metric = tools(drivingWarm, units = Units.Metric).run(summarize, KnownIssues(NoKnowledge)).told
        assertTrue("- vehicle speed: lowest 25 mph 3 s ago, highest 31 mph 1 s ago" in us, us)
        assertTrue("- vehicle speed: lowest 40 km/h 3 s ago, highest 50 km/h 1 s ago" in metric, metric)
    }

    @Test
    fun fuelTrimsReachOttoWithTheirSignSoALeanTrimCannotBeMisreadAsSmall() = runTest {
        val live = CallLive(
            LiveStatus.Sampling(setOf(LivePid.LongTermFuelTrimBank1, LivePid.ShortTermFuelTrimBank1)),
            mapOf(
                LivePid.ShortTermFuelTrimBank1 to listOf(LiveSample(second(9), Reading.Read(-3.125))),
                LivePid.LongTermFuelTrimBank1 to listOf(LiveSample(second(9), Reading.Read(10.15625))),
            ),
        )
        val lines = LiveBlock.of(tools(live).live()).text.lines()
        assertEquals("- short term fuel trim bank 1: -3.1 %, 1 s ago", lines[2])
        assertEquals("- long term fuel trim bank 1: +10.2 %, 1 s ago", lines[3])
    }

    @Test
    fun oneValueTheRunningCarDoesNotAnswerIsAnUnsupportedRequestNotAnIgnitionThatIsOff() = runTest {
        val live = CallLive(
            LiveStatus.Sampling(setOf(LivePid.EngineSpeed, LivePid.CoolantTemperature)),
            mapOf(
                LivePid.CoolantTemperature to listOf(LiveSample(second(9), Reading.Read(83.0))),
                LivePid.EngineSpeed to listOf(LiveSample(second(9), Reading.NotRead.NoData)),
            ),
        )
        val text = LiveBlock.of(tools(live).live()).text
        assertTrue("- engine speed: not read (the car's computer did not answer that request; it may not support it), 1 s ago" in text, text)
        assertTrue("ignition" !in text, text)
    }
}
