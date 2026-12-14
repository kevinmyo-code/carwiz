package app.otto.obd

import app.otto.model.Vin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

class ScanFreezeFrameTest {
    private val carWithACode = obdLinkCx + mapOf(
        "0902" to "NO DATA",
        "03" to "43010420",
        "07" to "4700",
        "0A" to "4A00",
        "0101" to "4101810775 04",
        "020200" to "4202000420",
        "020000" to "42000018000000",
        "020400" to "42040033",
        "020500" to "4205007B",
    )

    private val sixValues = mapOf(
        "020000" to "420000181A8000",
        "020400" to "42040033",
        "020500" to "4205007B",
        "020C00" to "420C001AF8",
        "020D00" to "420D0040",
        "020F00" to "420F0050",
        "021100" to "42110033",
    )
    private val sixPids = listOf(
        LivePid.EngineLoad,
        LivePid.CoolantTemperature,
        LivePid.EngineSpeed,
        LivePid.VehicleSpeed,
        LivePid.IntakeAirTemperature,
        LivePid.ThrottlePosition,
    )
    private val valueRequests = sixValues.keys - "020000"

    private suspend fun TestScope.scan(
        replies: Map<String, String>,
        delays: Map<String, Duration> = emptyMap(),
        frameWanted: FrameWanted = FrameWanted.Always,
    ): Pair<CarScan, List<String>> {
        val adapter = FakeAdapter(backgroundScope, replies, delays)
        val scan = (adapter.oneScan(time = testScheduler.timeSource, frameWanted = frameWanted) as ScanOutcome.Scanned).scan
        return scan to adapter.sent
    }

    @Test
    fun aScanThatFindsAStoredCodeKeepsTheFrameTheCarStoredWithIt() = runTest {
        val expected = FreezeFrame.Stored(
            code = DtcCode.parse("P0420")!!,
            values = mapOf(LivePid.EngineLoad to Reading.Read(20.0), LivePid.CoolantTemperature to Reading.Read(83.0)),
            oxygenSensors = OxygenSensorLayout.Unknown,
        )
        assertEquals(Reading.Read(expected), scan(carWithACode).first.freezeFrame)
    }

    @Test
    fun aScanWithNoStoredCodeNeverAsksForAFrame() = runTest {
        val (read, sent) = scan(carWithACode + ("03" to "4300"))
        assertNull(read.freezeFrame)
        assertTrue(sent.none { it.startsWith("02") })
    }

    @Test
    fun aScanWhoseStoredCodesFailedToReadNeverAsksForAFrame() = runTest {
        val (read, sent) = scan(carWithACode + ("03" to "NO DATA"))
        assertNull(read.freezeFrame)
        assertTrue(sent.none { it.startsWith("02") })
    }

    @Test
    fun aFrameThatFailsToReadIsAFailedReadAndTheScanKeepsEverythingElse() = runTest {
        val (read, _) = scan(carWithACode + ("020200" to "NO DATA"))
        assertEquals(Reading.NotRead.NoData, read.freezeFrame)
        assertEquals(Reading.Read(listOf(DtcCode.parse("P0420")!!)), read.stored)
        assertTrue(read.readiness is Reading.Read)
    }

    @Test
    fun aScanNeverAsksForAFrameTheCallerDoesNotWantAndTellsItTheCodesItFound() = runTest {
        val asked = mutableListOf<Pair<Reading<Vin>, List<DtcCode>>>()
        val (read, sent) = scan(carWithACode, frameWanted = { vin, stored -> asked += vin to stored; false })
        assertNull(read.freezeFrame)
        assertTrue(sent.none { it.startsWith("02") })
        assertEquals(listOf<Pair<Reading<Vin>, List<DtcCode>>>(Reading.NotRead.NoData to listOf(DtcCode.parse("P0420")!!)), asked)
    }

    @Test
    fun aFrameWhoseValuesTimeOutStopsAfterTwoAndTheScanFinishes() = runTest {
        val started = currentTime
        val (read, sent) = scan(carWithACode + sixValues, delays = valueRequests.associateWith { 10.minutes })
        val frame = assertIs<FreezeFrame.Stored>(assertIs<Reading.Read<FreezeFrame>>(read.freezeFrame).value)
        assertEquals(sixPids.associateWith { Reading.NotRead.TimedOut }, frame.values)
        assertEquals(2, sent.count { it in valueRequests })
        assertEquals(Reading.Read(emptyList()), read.pending)
        assertTrue(currentTime - started < 20_000, "the scan took ${currentTime - started} ms")
    }

    @Test
    fun aSlowFrameStopsAskingAfterEightSecondsAndKeepsWhatItRead() = runTest {
        val (read, sent) = scan(carWithACode + sixValues, delays = valueRequests.associateWith { 3.seconds })
        val frame = assertIs<FreezeFrame.Stored>(assertIs<Reading.Read<FreezeFrame>>(read.freezeFrame).value)
        val expected = mapOf(
            LivePid.EngineLoad to Reading.Read(20.0),
            LivePid.CoolantTemperature to Reading.Read(83.0),
            LivePid.EngineSpeed to Reading.Read(1726.0),
            LivePid.VehicleSpeed to Reading.NotRead.TimedOut,
            LivePid.IntakeAirTemperature to Reading.NotRead.TimedOut,
            LivePid.ThrottlePosition to Reading.NotRead.TimedOut,
        )
        assertEquals(expected, frame.values)
        assertEquals(3, sent.count { it in valueRequests })
    }
}
