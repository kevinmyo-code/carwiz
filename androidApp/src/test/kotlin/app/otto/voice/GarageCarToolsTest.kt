package app.otto.voice

import app.otto.garage.CallLive
import app.otto.garage.LiveSample
import app.otto.garage.LiveStatus
import app.otto.garage.CallRead
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TestTimeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class GarageCarToolsTest {
    private val time = TestTimeSource()
    private val callStart = time.markNow()

    init {
        time += 10.seconds
    }

    private val readNow = ModelEvent.ToolCall("read_live_data", emptyMap())

    private fun tools(live: CallLive, car: () -> CarSnapshot = { CarSnapshot.NoCar }, units: Units = Units.UsCustomary) =
        GarageCarTools(car, { AdapterSeen.Never }, MutableStateFlow(live), NoDetailsBook, NoMaintenance, NoAdapterSetup, NoPortLocations, units, time, frame = { CallRead.NoAdapter }, tests = { CallRead.NoAdapter }, now = { Instant.DISTANT_PAST })

    private fun second(s: Int) = callStart + s.seconds

    @Test
    fun ottoSeesTheSelectedCarAsTheGarageChangesIt() {
        var garageCar: CarSnapshot = CarSnapshot.NoCar
        val tools = tools(CallLive.Off, { garageCar })
        garageCar = CarSnapshot.NotScanned("GTI", nothingMissing)
        assertEquals(CarSnapshot.NotScanned("GTI", nothingMissing), tools.car())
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
        val answer = tools(live).run(readNow, KnownIssues(NoKnowledge))
        val lines = answer.lines()
        assertEquals("- engine speed: 1726 rpm, 2 s ago", lines[1])
        assertEquals("- vehicle speed: not read (timed out), 1 s ago", lines[2])
        assertTrue(lines[3].startsWith("Not supported by this car: engine load, coolant temperature, "))
        assertTrue("engine speed," !in lines[3])
    }

    @Test
    fun aSilentCarAndAMissingAdapterAreToldApart() = runTest {
        assertTrue(tools(CallLive(LiveStatus.CarSilent(Reading.NotRead.NoData), emptyMap())).run(readNow, KnownIssues(NoKnowledge)).contains("not answering live data requests (no data)"))
        assertTrue(tools(CallLive(LiveStatus.NoAdapter, emptyMap())).run(readNow, KnownIssues(NoKnowledge)).contains("the adapter is not connected"))
        assertTrue(tools(CallLive(LiveStatus.Asking, emptyMap())).run(readNow, KnownIssues(NoKnowledge)).startsWith("Live data is still starting"))
        assertTrue(tools(CallLive(LiveStatus.NothingSupported, emptyMap())).run(readNow, KnownIssues(NoKnowledge)).startsWith("This car reports none of the live values"))
    }

    @Test
    fun oxygenSensorsReachOttoNamedByTheCarsLayout() = runTest {
        val live = CallLive(
            LiveStatus.Sampling(setOf(LivePid.OxygenSensor3)),
            mapOf(LivePid.OxygenSensor3 to listOf(LiveSample(second(9), Reading.Read(0.45)))),
            OxygenSensorLayout.FourBanksOfTwo,
        )
        val answer = tools(live).run(readNow, KnownIssues(NoKnowledge))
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
        val answer = tools(drivingWarm, units = Units.UsCustomary).run(readNow, KnownIssues(NoKnowledge))
        assertTrue("- coolant temperature: 194 °F, 2 s ago" in answer, answer)
        assertTrue("- vehicle speed: 31 mph, 1 s ago" in answer, answer)
        assertTrue("- intake air temperature: 77 °F, 2 s ago" in answer, answer)
    }

    @Test
    fun aPhoneElsewhereHearsSpeedInKilometresPerHourAndTemperaturesInCelsius() = runTest {
        val answer = tools(drivingWarm, units = Units.Metric).run(readNow, KnownIssues(NoKnowledge))
        assertTrue("- coolant temperature: 90 °C, 2 s ago" in answer, answer)
        assertTrue("- vehicle speed: 50 km/h, 1 s ago" in answer, answer)
        assertTrue("- intake air temperature: 25 °C, 2 s ago" in answer, answer)
    }

    @Test
    fun aSummaryGivesTheLowestAndHighestInThePhonesUnits() = runTest {
        val summarize = ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "10"))
        val us = tools(drivingWarm, units = Units.UsCustomary).run(summarize, KnownIssues(NoKnowledge))
        val metric = tools(drivingWarm, units = Units.Metric).run(summarize, KnownIssues(NoKnowledge))
        assertTrue("- vehicle speed: lowest 25 mph 3 s ago, highest 31 mph 1 s ago" in us, us)
        assertTrue("- vehicle speed: lowest 40 km/h 3 s ago, highest 50 km/h 1 s ago" in metric, metric)
    }
}
