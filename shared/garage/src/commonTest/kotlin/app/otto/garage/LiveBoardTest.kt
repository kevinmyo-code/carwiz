package app.otto.garage

import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class LiveBoardTest {
    private val clock = TestTimeSource()
    private val start = clock.markNow()

    private fun at(after: Duration, reading: Reading<Double>) = LiveSample(start + after, reading)

    private fun board(samples: Map<LivePid, List<LiveSample>>, now: Duration = 5.minutes, units: Units = Units.Metric, sweepTook: Duration = Duration.ZERO) =
        LiveBoard.of(CallLive(LiveStatus.Sampling(samples.keys), samples, sweepTook = sweepTook), start + now, units)

    private fun LiveBoard.only() = values.single()

    @Test
    fun aFailedReadBreaksTheTraceAndTheStatsCountOnlyReadValues() {
        val speed = board(mapOf(LivePid.EngineSpeed to listOf(at(3.minutes, Reading.Read(800.0)), at(4.minutes, Reading.NotRead.NoData), at(5.minutes, Reading.Read(2400.0))))).only()
        assertEquals(listOf(0.0, null, 1.0), speed.trace.map { it.y })
        assertEquals("2,400", speed.newest)
        assertEquals(ValueStats("800", "2,400", "1,600"), speed.stats)
    }

    @Test
    fun aSteadyValueDrawsAFlatLineAcrossTheMiddle() {
        val coolant = board(mapOf(LivePid.CoolantTemperature to (0..3).map { at(4.minutes + it.seconds, Reading.Read(90.0)) })).only()
        assertEquals(List(4) { 0.5 }, coolant.trace.map { it.y })
        assertEquals(ValueStats("90", "90", "90"), coolant.stats)
    }

    @Test
    fun theTraceSpansTheFiveMinuteWindowAndDropsOlderSamples() {
        val samples = listOf(at(Duration.ZERO, Reading.Read(10.0)), at(1.minutes, Reading.Read(20.0)), at(6.minutes, Reading.Read(30.0)))
        val load = board(mapOf(LivePid.EngineLoad to samples), now = 6.minutes).only()
        assertEquals(listOf(0.0, 1.0), load.trace.map { it.x })
        assertEquals(ValueStats("20.0", "30.0", "25.0"), load.stats)
    }

    @Test
    fun aNewestReadThatFailedShowsNoNewestValue() {
        val trim = board(mapOf(LivePid.LongTermFuelTrimBank1 to listOf(at(4.minutes, Reading.Read(9.0)), at(5.minutes, Reading.NotRead.TimedOut)))).only()
        assertNull(trim.newest)
        assertEquals(ValueStats("+9.0", "+9.0", "+9.0"), trim.stats)
    }

    @Test
    fun aValueReadMoreThanAFewSecondsAgoIsNotShownAsTheNewest() {
        val speed = mapOf(LivePid.EngineSpeed to listOf(at(1.minutes, Reading.Read(2400.0))))
        assertEquals("2,400", board(speed, now = 1.minutes + 5.seconds).only().newest)
        val late = board(speed, now = 1.minutes + 6.seconds).only()
        assertNull(late.newest)
        assertEquals(ValueStats("2,400", "2,400", "2,400"), late.stats)
    }

    @Test
    fun aSlowCarKeepsItsNewestValueUntilTwoMoreSweepsShouldHaveReadIt() {
        val speed = mapOf(LivePid.EngineSpeed to listOf(at(1.minutes, Reading.Read(2400.0))))
        assertEquals("2,400", board(speed, now = 1.minutes + 13.seconds, sweepTook = 4.seconds).only().newest)
        assertNull(board(speed, now = 1.minutes + 14.seconds, sweepTook = 4.seconds).only().newest)
    }

    @Test
    fun aValueThatNeverReadHasNoStatsAndAnUnbrokenRunOfGaps() {
        val volts = board(mapOf(LivePid.ControlModuleVoltage to listOf(at(4.minutes, Reading.NotRead.NoData), at(5.minutes, Reading.NotRead.NoData)))).only()
        assertNull(volts.newest)
        assertNull(volts.stats)
        assertEquals(listOf(null, null), volts.trace.map { it.y })
    }

    @Test
    fun theFocusIsTheChosenValueThenEngineSpeedThenTheFirstValue() {
        val read = listOf(at(5.minutes, Reading.Read(1.0)))
        val withSpeed = board(mapOf(LivePid.CoolantTemperature to read, LivePid.EngineSpeed to read, LivePid.VehicleSpeed to read))
        assertEquals(LivePid.EngineSpeed, withSpeed.focus(null)?.pid)
        assertEquals(LivePid.VehicleSpeed, withSpeed.focus(LivePid.VehicleSpeed)?.pid)
        assertEquals(LivePid.EngineSpeed, withSpeed.focus(LivePid.FuelLevel)?.pid)
        assertEquals(listOf(LivePid.CoolantTemperature, LivePid.EngineSpeed), withSpeed.others(LivePid.VehicleSpeed).map { it.pid })
        val withoutSpeed = board(mapOf(LivePid.VehicleSpeed to read, LivePid.CoolantTemperature to read))
        assertEquals(LivePid.CoolantTemperature, withoutSpeed.focus(null)?.pid)
        assertNull(LiveBoard.Starting.focus(null))
    }

    @Test
    fun valuesAreNamedAndShownInTheUsersUnits() {
        val coolant = board(mapOf(LivePid.CoolantTemperature to listOf(at(5.minutes, Reading.Read(100.0)))), units = Units.UsCustomary).only()
        assertEquals("Coolant", coolant.name)
        assertEquals("°F", coolant.unit)
        assertEquals("212", coolant.newest)
    }

    @Test
    fun aTileShortensAUnitThatWouldNotFit() {
        assertEquals("° BTDC", board(mapOf(LivePid.TimingAdvance to listOf(at(5.minutes, Reading.Read(14.0))))).only().unit)
    }

    @Test
    fun onceTheCarStopsAnsweringNoOldValueReadsAsTheNewest() {
        val samples = mapOf(LivePid.EngineSpeed to listOf(at(4.minutes, Reading.Read(800.0)), at(5.minutes, Reading.Read(820.0))))
        listOf(LiveStatus.NoAdapter, LiveStatus.CarSilent(Reading.NotRead.NoData), LiveStatus.Asking).forEach { status ->
            val speed = LiveBoard.of(CallLive(status, samples), start + 5.minutes, Units.Metric).only()
            assertNull(speed.newest, "$status")
            assertEquals(ValueStats("800", "820", "810"), speed.stats)
            assertEquals(2, speed.trace.size)
        }
    }

    @Test
    fun theStatusSaysWhatTheRecorderIsDoing() {
        val statuses = listOf(LiveStatus.Off, LiveStatus.Asking, LiveStatus.NoAdapter, LiveStatus.CarSilent(Reading.NotRead.NoData), LiveStatus.NothingSupported, LiveStatus.Sampling(setOf(LivePid.EngineSpeed, LivePid.EngineLoad)))
        assertEquals(
            listOf(BoardStatus.Starting, BoardStatus.Starting, BoardStatus.NoAdapter, BoardStatus.CarSilent, BoardStatus.NothingSupported, BoardStatus.Reading(2)),
            statuses.map { LiveBoard.of(CallLive(it, emptyMap()), start, Units.Metric).status },
        )
    }
}
