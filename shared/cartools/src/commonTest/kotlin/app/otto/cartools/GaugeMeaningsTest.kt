package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.LiveSample
import app.otto.garage.LiveStatus
import app.otto.garage.frameRange
import app.otto.model.CarDetails
import app.otto.model.Fuel
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.obd.LiveUnit
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import app.otto.voice.GaugeMeaning
import app.otto.voice.JudgedReading
import app.otto.voice.LiveBlock
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class GaugeMeaningsTest {
    private val start = TestTimeSource().markNow()
    private val now = start + 300.seconds
    private val jeep = CarDetails.None.copy(make = "Jeep", fuel = Fuel.Gasoline)

    private fun read(vararg values: Pair<Int, Double>) = values.map { (second, value) -> LiveSample(start + second.seconds, Reading.Read(value)) }

    private fun failed(second: Int) = listOf(LiveSample(start + second.seconds, Reading.NotRead.TimedOut))

    private fun window(samples: Map<LivePid, List<LiveSample>>, car: CarDetails = jeep, status: LiveStatus = LiveStatus.Sampling(samples.keys)) =
        liveWindow(CallLive(status, samples), now, Units.UsCustomary, car)

    private fun LivePid.meaning(vararg samples: Pair<LivePid, List<LiveSample>>, car: CarDetails = jeep, status: LiveStatus? = null): GaugeMeaning? =
        judged(*samples, car = car, status = status)?.meaning

    private fun LivePid.judged(vararg samples: Pair<LivePid, List<LiveSample>>, car: CarDetails = jeep, status: LiveStatus? = null): JudgedReading? {
        val live = samples.toMap()
        val window = window(live, car, status ?: LiveStatus.Sampling(live.keys))
        return window.series.single { it.name == labelIn(OxygenSensorLayout.Unknown) }.judged
    }

    private fun coolant(samples: List<LiveSample>, car: CarDetails = jeep, engineSpeed: Double = 800.0) =
        LivePid.CoolantTemperature.meaning(LivePid.CoolantTemperature to samples, LivePid.EngineSpeed to read(299 to engineSpeed), car = car)

    @Test
    fun coolantIsJudgedInCelsiusWhateverUnitsThePhoneShows() {
        assertEquals(GaugeMeaning.Normal, coolant(read(299 to 80.0)))
        assertEquals(GaugeMeaning.Normal, coolant(read(299 to 105.0)))
        assertEquals(GaugeMeaning.AboveNormal, coolant(read(299 to 106.0)))
        assertEquals(GaugeMeaning.AboveNormal, coolant(read(299 to 114.0)))
        assertEquals(GaugeMeaning.Overheating, coolant(read(299 to 115.0)))
    }

    @Test
    fun coolantIsJudgedByTheRangeOfTheCarsMake() {
        assertEquals(GaugeMeaning.Normal, coolant(read(299 to 77.0), car = CarDetails.None.copy(make = "Honda")))
        assertEquals(GaugeMeaning.Normal, coolant(read(299 to 110.0), car = CarDetails.None.copy(make = "BMW")))
    }

    @Test
    fun aColdEngineThatIsClimbingIsWarmingUpAndNotAtFault() {
        assertEquals(GaugeMeaning.WarmingUp, coolant(read(290 to 40.0, 299 to 43.0)))
        assertEquals(GaugeMeaning.WarmingUp, coolant(read(10 to 40.0, 299 to 60.0)))
    }

    @Test
    fun aColdEngineIsCalledStuckOnlyAfterTwoMinutesWithoutAClimb() {
        assertEquals(GaugeMeaning.BelowNormal, coolant(read(299 to 60.0)))
        assertEquals(GaugeMeaning.BelowNormal, coolant(read(180 to 60.0, 299 to 62.0)))
        assertEquals(GaugeMeaning.NotWarmingUp, coolant(read(179 to 60.0, 299 to 62.0)))
    }

    @Test
    fun coldCoolantWithTheEngineOffIsJustCool() {
        assertEquals(GaugeMeaning.Cool, coolant(read(10 to 60.0, 299 to 58.0), engineSpeed = 0.0))
        assertEquals(GaugeMeaning.Overheating, coolant(read(299 to 118.0), engineSpeed = 0.0))
    }

    private fun coolantBeside(engineSpeed: List<LiveSample>, coolant: List<LiveSample>) =
        LivePid.CoolantTemperature.meaning(LivePid.CoolantTemperature to coolant, LivePid.EngineSpeed to engineSpeed)

    private fun steady(celsius: Double, seconds: IntProgression) = read(*seconds.map { it to celsius }.toTypedArray())

    @Test
    fun minutesWithOnlyTheIgnitionOnDoNotCountAgainstAColdEngine() {
        val justStarted = read(100 to 0.0, 280 to 0.0, 290 to 900.0, 299 to 900.0)
        assertEquals(GaugeMeaning.BelowNormal, coolantBeside(justStarted, steady(20.0, 100..298 step 9)))
        assertEquals(GaugeMeaning.BelowNormal, coolantBeside(read(280 to 0.0) + failed(285) + read(299 to 900.0), steady(20.0, 100..298 step 9)))
    }

    @Test
    fun aColdEngineIsCalledStuckOnlyAfterTwoMinutesOfRunningWithoutAClimb() {
        val startedAfter100 = read(100 to 0.0, 101 to 900.0, 299 to 900.0)
        assertEquals(GaugeMeaning.NotWarmingUp, coolantBeside(startedAfter100, read(50 to 20.0, 179 to 20.0, 299 to 21.0)))
        assertEquals(GaugeMeaning.BelowNormal, coolantBeside(startedAfter100, read(50 to 20.0, 180 to 20.0, 299 to 21.0)))
    }

    @Test
    fun onlyAClimbSinceTheEngineStartedCountsAsWarmingUp() {
        val startedAfter200 = read(200 to 0.0, 201 to 900.0, 299 to 900.0)
        assertEquals(GaugeMeaning.WarmingUp, coolantBeside(startedAfter200, read(150 to 20.0, 210 to 20.0, 299 to 23.0)))
        assertEquals(GaugeMeaning.BelowNormal, coolantBeside(startedAfter200, read(150 to 20.0, 210 to 25.0, 299 to 26.0)))
    }

    @Test
    fun coolantNotReadSinceTheEngineStartedIsStillJudgedByHowWarmItIs() {
        val startedAfter290 = read(290 to 0.0, 299 to 900.0)
        assertEquals(GaugeMeaning.BelowNormal, coolantBeside(startedAfter290, read(100 to 20.0, 289 to 20.0)))
        assertEquals(GaugeMeaning.Normal, coolantBeside(startedAfter290, read(100 to 90.0, 289 to 90.0)))
        assertEquals(GaugeMeaning.Overheating, coolantBeside(startedAfter290, read(100 to 90.0, 289 to 118.0)))
    }

    @Test
    fun aCarThatReportsNoEngineSpeedCountsEveryCoolantReading() {
        assertEquals(GaugeMeaning.NotWarmingUp, LivePid.CoolantTemperature.meaning(LivePid.CoolantTemperature to read(179 to 20.0, 299 to 21.0)))
        assertEquals(GaugeMeaning.NotWarmingUp, coolantBeside(failed(299), read(179 to 20.0, 299 to 21.0)))
    }

    private val trims = listOf(LivePid.ShortTermFuelTrimBank1, LivePid.LongTermFuelTrimBank1, LivePid.ShortTermFuelTrimBank2, LivePid.LongTermFuelTrimBank2)

    @Test
    fun everyFuelTrimSaysWhetherTheEngineRunsLeanOrRich() {
        trims.forEach { trim ->
            assertEquals(GaugeMeaning.NormalOnTheLeanSide, trim.meaning(trim to read(299 to 10.0)), "$trim")
            assertEquals(GaugeMeaning.NormalOnTheRichSide, trim.meaning(trim to read(299 to -10.0)), "$trim")
            assertEquals(GaugeMeaning.AddingFuel, trim.meaning(trim to read(299 to 10.2)), "$trim")
            assertEquals(GaugeMeaning.CuttingFuel, trim.meaning(trim to read(299 to -10.2)), "$trim")
        }
    }

    @Test
    fun aNormalTrimNamesASideOnlyWhenItIsClearlyOffZero() {
        mapOf(
            -5.5 to GaugeMeaning.NormalOnTheRichSide,
            -4.7 to GaugeMeaning.Normal,
            0.0 to GaugeMeaning.Normal,
            4.7 to GaugeMeaning.Normal,
            5.5 to GaugeMeaning.NormalOnTheLeanSide,
        ).forEach { (percent, meaning) ->
            trims.forEach { trim -> assertEquals(meaning, trim.meaning(trim to read(299 to percent)), "$trim at $percent") }
        }
    }

    @Test
    fun aTrimThatSpikesForOneSecondIsStillNormal() {
        val calm = (270..298).map { it to 2.0 }.toTypedArray()
        assertEquals(GaugeMeaning.Normal, LivePid.ShortTermFuelTrimBank1.meaning(LivePid.ShortTermFuelTrimBank1 to read(*calm, 299 to 25.0)))
    }

    @Test
    fun aTrimIsJudgedByItsLastThirtySecondsOnly() {
        val calmThenLean = ((100..268).map { it to 0.0 } + (270..299).map { it to 14.0 }).toTypedArray()
        assertEquals(GaugeMeaning.AddingFuel, LivePid.LongTermFuelTrimBank1.meaning(LivePid.LongTermFuelTrimBank1 to read(*calmThenLean)))
    }

    @Test
    fun aTrimCarriesTheMeanItWasJudgedByAndNotItsNewestSpike() {
        val samples = ((100..268).map { it to -20.0 } + (270..298).map { it to 2.0 } + (299 to 25.0)).toTypedArray()
        trims.forEach { trim ->
            val judged = trim.judged(trim to read(*samples))!!
            assertEquals(GaugeMeaning.Normal, judged.meaning, "$trim")
            assertEquals(2.77, judged.value, 0.01, "$trim")
        }
    }

    @Test
    fun onlyATrimsNumberIsToldAsAnAverage() {
        val live = window(mapOf(LivePid.ShortTermFuelTrimBank1 to read(298 to 4.0, 299 to 5.6), LivePid.CoolantTemperature to read(298 to 70.0, 299 to 90.0)))
        val told = LiveBlock.of(live, "How hot is it, and how are my fuel trims?", emptyList()).text
        assertContains(told, "- short term fuel trim bank 1: normal, averaging +4.8 %\n")
        assertContains(told, "- coolant temperature: normal, 194 °F\n")
    }

    @Test
    fun everyOtherJudgedGaugeCarriesItsNewestValueInTheUnitThePhoneShows() {
        assertEquals(JudgedReading(GaugeMeaning.Normal, 194.0), LivePid.CoolantTemperature.judged(LivePid.CoolantTemperature to read(290 to 70.0, 299 to 90.0)))
        assertEquals(JudgedReading(GaugeMeaning.EngineRunning, 2100.0), LivePid.EngineSpeed.judged(LivePid.EngineSpeed to read(290 to 700.0, 299 to 2100.0)))
        assertEquals(62.1, LivePid.VehicleSpeed.judged(LivePid.VehicleSpeed to read(290 to 0.0, 299 to 100.0))!!.value, 0.1)
    }

    private fun engineSpeed(rpm: Double, coolant: Double = 90.0, speed: Double = 0.0, car: CarDetails = jeep) = LivePid.EngineSpeed.meaning(
        LivePid.EngineSpeed to read(299 to rpm),
        LivePid.CoolantTemperature to read(299 to coolant),
        LivePid.VehicleSpeed to read(299 to speed),
        car = car,
    )

    @Test
    fun aWarmGasolineIdleIsNormalOrSlowAndAHighIdleOrAParkedRevIsFasterThanOne() {
        assertEquals(GaugeMeaning.IdlesNormally, engineSpeed(700.0))
        assertEquals(GaugeMeaning.IdlesSlowly, engineSpeed(350.0))
        assertEquals(GaugeMeaning.FasterThanAnIdle, engineSpeed(1400.0))
        assertEquals(GaugeMeaning.FasterThanAnIdle, engineSpeed(3000.0))
        assertEquals(GaugeMeaning.EngineOff, engineSpeed(0.0))
    }

    @Test
    fun anEngineWithNoNormalIdleIsJustRunning() {
        assertEquals(GaugeMeaning.EngineRunning, engineSpeed(350.0, coolant = 30.0))
        assertEquals(GaugeMeaning.EngineRunning, engineSpeed(350.0, speed = 50.0))
        assertEquals(GaugeMeaning.EngineRunning, engineSpeed(350.0, car = jeep.copy(fuel = Fuel.Diesel)))
    }

    private fun LivePid.atAWarmIdle(value: Double) =
        meaning(this to read(299 to value), LivePid.EngineSpeed to read(299 to 750.0), LivePid.CoolantTemperature to read(299 to 90.0), LivePid.VehicleSpeed to read(299 to 0.0))?.words

    @Test
    fun loadAirFlowAndTimingAreJudgedAtAWarmIdle() {
        mapOf(
            LivePid.EngineLoad to listOf(0.4, 25.0, 60.0),
            LivePid.MassAirFlow to listOf(0.5, 4.0, 15.0),
            LivePid.TimingAdvance to listOf(-6.0, 12.0, 35.0),
        ).forEach { (gauge, readings) ->
            assertEquals(listOf("lower than normal for a warm idle", "normal", "higher than normal for a warm idle"), readings.map { gauge.atAWarmIdle(it) }, "$gauge")
        }
    }

    @Test
    fun aWidebandSensorReadsRichOrLeanAtAWarmIdle() {
        LivePid.entries.filter { it.unit == LiveUnit.Lambda }.forEach { sensor ->
            assertEquals(listOf("reads rich for a warm idle", "normal", "reads lean for a warm idle"), listOf(0.7, 1.0, 1.3).map { sensor.atAWarmIdle(it) }, "$sensor")
        }
    }

    private val narrowbandSensors = LivePid.entries.filter { it.unit == LiveUnit.Volts } - LivePid.ControlModuleVoltage

    @Test
    fun aNarrowbandSensorIsNeverJudgedBecauseItSwingsOverItsWholeRange() {
        narrowbandSensors.forEach { sensor -> assertEquals(listOf(null, null), listOf(0.1, 0.9).map { sensor.atAWarmIdle(it) }, "$sensor") }
    }

    private class Moment(val name: String, val rpm: Double, val coolant: Double = 90.0, val speed: Double = 0.0, val fuel: Fuel = Fuel.Gasoline, val status: LiveStatus? = null)

    @Test
    fun onlyReadingsWithNoNormalRangeRightNowAreListedAsHavingNone() {
        listOf(
            Moment("a warm idle", rpm = 750.0),
            Moment("a warm idle, then no adapter", rpm = 750.0, status = LiveStatus.NoAdapter),
            Moment("a warm idle, then a silent car", rpm = 750.0, status = LiveStatus.CarSilent(Reading.NotRead.NoData)),
            Moment("a warm diesel idle", rpm = 750.0, fuel = Fuel.Diesel),
            Moment("a parked rev", rpm = 3000.0),
            Moment("a cold idle", rpm = 1300.0, coolant = 20.0),
            Moment("a drive", rpm = 2200.0, speed = 80.0),
            Moment("the engine off", rpm = 0.0),
        ).forEach { moment ->
            val known = mapOf(LivePid.EngineSpeed to moment.rpm, LivePid.CoolantTemperature to moment.coolant, LivePid.VehicleSpeed to moment.speed)
            val values = LivePid.entries.associateWith { Reading.Read(known[it] ?: 0.9) }
            val live = window(values.mapValues { (_, value) -> read(299 to value.value) }, jeep.copy(fuel = moment.fuel), moment.status ?: LiveStatus.Sampling(values.keys))
            val told = LiveBlock.of(live, null, emptyList()).text.lines()
            val listed = told.single { it.startsWith("Also read, with no normal range") }.substringAfter(": ").removeSuffix(".").split(", ")
            val withARange = LivePid.entries.filter { it.frameRange(jeep.make).normalFor(values, moment.fuel) != null } - narrowbandSensors
            assertEquals(emptyList(), withARange.filter { it.labelIn(OxygenSensorLayout.Unknown) in listed }, moment.name)
        }
    }

    @Test
    fun vehicleSpeedSaysWhetherTheCarMoves() {
        assertEquals(GaugeMeaning.Standing, LivePid.VehicleSpeed.meaning(LivePid.VehicleSpeed to read(299 to 0.0)))
        assertEquals(GaugeMeaning.Moving, LivePid.VehicleSpeed.meaning(LivePid.VehicleSpeed to read(299 to 1.0)))
    }

    @Test
    fun aGaugeThatCannotBeJudgedHasNoMeaning() {
        listOf(LivePid.EngineLoad, LivePid.MassAirFlow, LivePid.ControlModuleVoltage, LivePid.OxygenSensor1, LivePid.WidebandSensor1, LivePid.FuelLevel).forEach {
            assertNull(it.meaning(it to read(299 to 0.9)), "$it")
        }
    }

    @Test
    fun aGaugeWhoseNewestReadFailedHasNoMeaning() {
        assertNull(coolant(read(298 to 90.0) + failed(299)))
    }

    @Test
    fun onceTheReadsStopEachGaugeKeepsTheMeaningOfItsLastValue() {
        val hot = LivePid.CoolantTemperature to read(100 to 118.0) + failed(299)
        val lean = LivePid.LongTermFuelTrimBank1 to read(100 to 15.0)
        listOf(LiveStatus.CarSilent(Reading.NotRead.NoData), LiveStatus.NoAdapter).forEach {
            assertEquals(GaugeMeaning.Overheating, LivePid.CoolantTemperature.meaning(hot, lean, status = it))
            assertEquals(GaugeMeaning.AddingFuel, LivePid.LongTermFuelTrimBank1.meaning(hot, lean, status = it))
        }
    }

    @Test
    fun aGaugeThatWasNeverReadHasNoMeaning() {
        assertNull(LivePid.CoolantTemperature.meaning(LivePid.CoolantTemperature to failed(299), status = LiveStatus.CarSilent(Reading.NotRead.NoData)))
    }
}
