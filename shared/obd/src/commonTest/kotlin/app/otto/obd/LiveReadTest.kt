package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class LiveReadTest {
    private val firstRange = "0100" to "4100BE3FA813"
    private val secondRange = "0120" to "41208002B011"
    private val thirdRange = "0140" to "414040000000"
    private val car = obdLinkCx + listOf(firstRange, secondRange, thirdRange)

    private suspend fun <T> TestScope.read(replies: Map<String, String>, read: suspend Car.() -> T): T =
        FakeAdapter(backgroundScope, replies).elm327 { (startUp() as StartUp.Ready).car.read() }

    @Test
    fun theCarSaysWhichLiveValuesItSupportsAcrossItsRanges() = runTest {
        val supported = read(car) { supportedLive() }
        val expected = setOf(
            LivePid.EngineLoad,
            LivePid.CoolantTemperature,
            LivePid.ShortTermFuelTrimBank1,
            LivePid.LongTermFuelTrimBank1,
            LivePid.EngineSpeed,
            LivePid.VehicleSpeed,
            LivePid.TimingAdvance,
            LivePid.IntakeAirTemperature,
            LivePid.MassAirFlow,
            LivePid.ThrottlePosition,
            LivePid.OxygenSensor2,
            LivePid.FuelLevel,
            LivePid.WidebandCurrentSensor1,
            LivePid.ControlModuleVoltage,
        )
        assertEquals(Reading.Read(LiveSupport(expected, OxygenSensorLayout.TwoBanksOfFour)), supported)
    }

    @Test
    fun oxygenSensorsAreNamedByTwoBanksOfFourWhenTheCarReportsThatLayout() = runTest {
        val support = supportFrom("4100BE3FB800")
        assertEquals(OxygenSensorLayout.TwoBanksOfFour, support.oxygenSensors)
        assertEquals("oxygen sensor bank 1 sensor 3", LivePid.OxygenSensor3.labelIn(support.oxygenSensors))
        assertEquals("oxygen sensor bank 2 sensor 1", LivePid.OxygenSensor5.labelIn(support.oxygenSensors))
    }

    @Test
    fun oxygenSensorsAreNamedByFourBanksOfTwoWhenTheCarReportsThatLayout() = runTest {
        val support = supportFrom("4100BE3F9E08")
        assertEquals(OxygenSensorLayout.FourBanksOfTwo, support.oxygenSensors)
        assertEquals("oxygen sensor bank 1 sensor 2", LivePid.OxygenSensor2.labelIn(support.oxygenSensors))
        assertEquals("oxygen sensor bank 2 sensor 1", LivePid.OxygenSensor3.labelIn(support.oxygenSensors))
        assertEquals("oxygen sensor bank 4 sensor 2", LivePid.OxygenSensor8.labelIn(support.oxygenSensors))
    }

    @Test
    fun oxygenSensorsGetNeutralNamesWhenTheLayoutIsUnknownOrContradictory() = runTest {
        listOf("4100BE3F8400", "4100BE3FA408").forEach { reply ->
            val support = supportFrom(reply)
            assertEquals(OxygenSensorLayout.Unknown, support.oxygenSensors, reply)
            assertEquals("oxygen sensor 3", LivePid.OxygenSensor3.labelIn(support.oxygenSensors), reply)
        }
    }

    @Test
    fun aValueThatIsNotAnOxygenSensorKeepsItsNameInEveryLayout() {
        OxygenSensorLayout.entries.forEach { layout ->
            assertEquals("engine speed", LivePid.EngineSpeed.labelIn(layout))
        }
    }

    private suspend fun TestScope.supportFrom(firstRangeReply: String): LiveSupport {
        val supported = read(obdLinkCx + ("0100" to firstRangeReply)) { supportedLive() }
        assertTrue(supported is Reading.Read, "$supported")
        return supported.value
    }

    @Test
    fun aRangeTheCarDoesNotClaimIsNeverAsked() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx + ("0100" to "4100BE3FA812"))
        val supported = adapter.elm327 { (startUp() as StartUp.Ready).car.supportedLive() }
        assertTrue(supported is Reading.Read)
        assertTrue(LivePid.FuelLevel !in supported.value.pids)
        assertTrue("0120" !in adapter.sent)
    }

    @Test
    fun valuesFromEveryControlUnitThatAnswersAreSupported() = runTest {
        val twoUnits = obdLinkCx + ("0100" to "4100BE3FA812\r410000000060")
        val supported = read(twoUnits) { supportedLive() }
        assertTrue(supported is Reading.Read)
        assertTrue(LivePid.OxygenSensor7 in supported.value.pids)
        assertTrue(LivePid.OxygenSensor8 in supported.value.pids)
        assertTrue(LivePid.EngineSpeed in supported.value.pids)
    }

    @Test
    fun aRangeTheCarClaimsButDoesNotAnswerFailsTheWholeAnswer() = runTest {
        val supported = read(obdLinkCx + firstRange + ("0120" to "NO DATA")) { supportedLive() }
        assertEquals(Reading.NotRead.NoData, supported)
    }

    @Test
    fun eachLiveValueIsDecodedWithItsSaeFormula() = runTest {
        val replies = mapOf(
            LivePid.EngineLoad to "410433",
            LivePid.CoolantTemperature to "41057B",
            LivePid.ShortTermFuelTrimBank1 to "41068A",
            LivePid.LongTermFuelTrimBank1 to "410770",
            LivePid.ShortTermFuelTrimBank2 to "410880",
            LivePid.LongTermFuelTrimBank2 to "410900",
            LivePid.EngineSpeed to "410C1AF8",
            LivePid.VehicleSpeed to "410D32",
            LivePid.TimingAdvance to "410E94",
            LivePid.IntakeAirTemperature to "410F41",
            LivePid.MassAirFlow to "41100190",
            LivePid.ThrottlePosition to "411133",
            LivePid.OxygenSensor1 to "41145AFF",
            LivePid.OxygenSensor2 to "4115C880",
            LivePid.OxygenSensor3 to "411600FF",
            LivePid.OxygenSensor4 to "4117FFFF",
            LivePid.OxygenSensor5 to "41180AFF",
            LivePid.OxygenSensor6 to "411964FF",
            LivePid.OxygenSensor7 to "411A14FF",
            LivePid.OxygenSensor8 to "411B28FF",
            LivePid.FuelLevel to "412FCC",
            LivePid.WidebandSensor1 to "412480008000",
            LivePid.WidebandSensor2 to "412578008000",
            LivePid.WidebandSensor3 to "412688008000",
            LivePid.WidebandSensor4 to "412740008000",
            LivePid.WidebandSensor5 to "4128C0008000",
            LivePid.WidebandSensor6 to "412981488000",
            LivePid.WidebandSensor7 to "412A7EB88000",
            LivePid.WidebandSensor8 to "412B00008000",
            LivePid.WidebandCurrentSensor1 to "413480008000",
            LivePid.WidebandCurrentSensor2 to "413578008000",
            LivePid.WidebandCurrentSensor3 to "413688008000",
            LivePid.WidebandCurrentSensor4 to "413740008000",
            LivePid.WidebandCurrentSensor5 to "4138C0008000",
            LivePid.WidebandCurrentSensor6 to "413981488000",
            LivePid.WidebandCurrentSensor7 to "413A7EB88000",
            LivePid.WidebandCurrentSensor8 to "413B00008000",
            LivePid.ControlModuleVoltage to "41423840",
        )
        val expected = mapOf(
            LivePid.EngineLoad to 20.0,
            LivePid.CoolantTemperature to 83.0,
            LivePid.ShortTermFuelTrimBank1 to 7.8125,
            LivePid.LongTermFuelTrimBank1 to -12.5,
            LivePid.ShortTermFuelTrimBank2 to 0.0,
            LivePid.LongTermFuelTrimBank2 to -100.0,
            LivePid.EngineSpeed to 1726.0,
            LivePid.VehicleSpeed to 50.0,
            LivePid.TimingAdvance to 10.0,
            LivePid.IntakeAirTemperature to 25.0,
            LivePid.MassAirFlow to 4.0,
            LivePid.ThrottlePosition to 20.0,
            LivePid.OxygenSensor1 to 0.45,
            LivePid.OxygenSensor2 to 1.0,
            LivePid.OxygenSensor3 to 0.0,
            LivePid.OxygenSensor4 to 1.275,
            LivePid.OxygenSensor5 to 0.05,
            LivePid.OxygenSensor6 to 0.5,
            LivePid.OxygenSensor7 to 0.1,
            LivePid.OxygenSensor8 to 0.2,
            LivePid.FuelLevel to 80.0,
            LivePid.WidebandSensor1 to 1.0,
            LivePid.WidebandSensor2 to 0.9375,
            LivePid.WidebandSensor3 to 1.0625,
            LivePid.WidebandSensor4 to 0.5,
            LivePid.WidebandSensor5 to 1.5,
            LivePid.WidebandSensor6 to 1.010009765625,
            LivePid.WidebandSensor7 to 0.989990234375,
            LivePid.WidebandSensor8 to 0.0,
            LivePid.WidebandCurrentSensor1 to 1.0,
            LivePid.WidebandCurrentSensor2 to 0.9375,
            LivePid.WidebandCurrentSensor3 to 1.0625,
            LivePid.WidebandCurrentSensor4 to 0.5,
            LivePid.WidebandCurrentSensor5 to 1.5,
            LivePid.WidebandCurrentSensor6 to 1.010009765625,
            LivePid.WidebandCurrentSensor7 to 0.989990234375,
            LivePid.WidebandCurrentSensor8 to 0.0,
            LivePid.ControlModuleVoltage to 14.4,
        )
        assertEquals(LivePid.entries.toSet(), replies.keys)
        val commands = replies.mapKeys { (pid, _) -> "01" + pid.pid.hexByte() }
        val read = read(car + commands) { LivePid.entries.associateWith { live(it) } }
        expected.forEach { (pid, value) ->
            val reading = read.getValue(pid)
            assertTrue(reading is Reading.Read, "$pid read as $reading")
            assertEquals(value, reading.value, 1e-4, "$pid")
        }
    }

    @Test
    fun aWidebandReplyWithoutItsSecondWordIsGarbled() = runTest {
        assertEquals(Reading.NotRead.Garbled, read(car + ("0124" to "41248000")) { live(LivePid.WidebandSensor1) })
    }

    @Test
    fun aReplyTooShortForItsValueIsGarbled() = runTest {
        assertEquals(Reading.NotRead.Garbled, read(car + ("010C" to "410C1A")) { live(LivePid.EngineSpeed) })
    }

    @Test
    fun aValueTheCarDoesNotAnswerIsNoDataNotZero() = runTest {
        assertEquals(Reading.NotRead.NoData, read(car + ("010D" to "NO DATA")) { live(LivePid.VehicleSpeed) })
    }

    @Test
    fun theFirstControlUnitToAnswerGivesTheValue() = runTest {
        assertEquals(Reading.Read(83.0), read(car + ("0105" to "41057B\r41057C")) { live(LivePid.CoolantTemperature) })
    }

    @Test
    fun aReadyAdapterReadsLiveValuesFromTheCarItFinds() = runTest {
        val adapter = FakeAdapter(backgroundScope, car + ("010C" to "410C1AF8"))
        val read = adapter.openAdapter { start ->
            val ready = (start as AdapterStart.Open).adapter
            ready.supportedLive() to ready.live(LivePid.EngineSpeed)
        }
        assertTrue(read.first is Reading.Read)
        assertEquals(Reading.Read(1726.0), read.second)
        assertEquals(1, adapter.sent.count { it == "ATDPN" })
    }

    @Test
    fun aReadyAdapterWithNoCarSaysWhyItCouldNotRead() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx + ("0100" to "UNABLE TO CONNECT"))
        val read = adapter.openAdapter { start -> (start as AdapterStart.Open).adapter.live(LivePid.EngineSpeed) }
        assertEquals(Reading.NotRead.AdapterError("UNABLE TO CONNECT"), read)
    }

    @Test
    fun aLinkThatDropsDuringALiveReadThrowsLinkClosed() = runTest {
        val adapter = FakeAdapter(backgroundScope, car, dropsOn = "010C")
        assertFailsWith<LinkClosedException> {
            adapter.openAdapter { start -> (start as AdapterStart.Open).adapter.live(LivePid.EngineSpeed) }
        }
    }
}
