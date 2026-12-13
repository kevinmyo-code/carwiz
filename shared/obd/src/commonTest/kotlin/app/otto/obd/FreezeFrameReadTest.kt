package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class FreezeFrameReadTest {
    private val cause = "020200" to "4202000301"
    private val firstRange = "020000" to "42000058180000"
    private val car = obdLinkCx + cause + firstRange + mapOf(
        "020400" to "42040033",
        "020500" to "4205007B",
        "020C00" to "420C001AF8",
        "020D00" to "NO DATA",
    )

    private suspend fun TestScope.frame(replies: Map<String, String>): Pair<Reading<FreezeFrame>, List<String>> {
        val adapter = FakeAdapter(backgroundScope, replies)
        val frame = adapter.openAdapter { start -> (start as AdapterStart.Open).adapter.freezeFrame() }
        return frame to adapter.sent
    }

    @Test
    fun theFrameNamesTheCodeThatStoredItAndHoldsEachSupportedValueDecodedLikeLiveData() = runTest {
        val expected = FreezeFrame.Stored(
            code = DtcCode.parse("P0301")!!,
            values = mapOf(
                LivePid.EngineLoad to Reading.Read(20.0),
                LivePid.CoolantTemperature to Reading.Read(83.0),
                LivePid.EngineSpeed to Reading.Read(1726.0),
                LivePid.VehicleSpeed to Reading.NotRead.NoData,
            ),
            oxygenSensors = OxygenSensorLayout.Unknown,
        )
        assertEquals(Reading.Read(expected), frame(car).first)
    }

    @Test
    fun aValueTheFrameDoesNotHoldIsNeverAskedAndIsNotZero() = runTest {
        val (read, sent) = frame(car)
        val stored = (read as Reading.Read).value as FreezeFrame.Stored
        assertTrue(LivePid.FuelLevel !in stored.values)
        assertTrue("022F00" !in sent)
        assertTrue("022000" !in sent)
    }

    @Test
    fun aCarWithNoFrameStoredSaysSoAndIsNotAskedForValues() = runTest {
        val (read, sent) = frame(car + ("020200" to "4202000000"))
        assertEquals(Reading.Read(FreezeFrame.NoneStored), read)
        assertTrue("020000" !in sent)
    }

    @Test
    fun aCauseTheCarDoesNotAnswerIsAFailedReadNotAnEmptyFrame() = runTest {
        assertEquals(Reading.NotRead.NoData, frame(car + ("020200" to "NO DATA")).first)
    }

    @Test
    fun aSupportRangeTheCarDoesNotAnswerFailsTheFrame() = runTest {
        assertEquals(Reading.NotRead.NoData, frame(car + ("020000" to "NO DATA")).first)
    }

    @Test
    fun theFrameNamesOxygenSensorsByTheLayoutItReports() = runTest {
        val replies = car + ("020000" to "42000040002400") + ("021600" to "42160050FF")
        val stored = (frame(replies).first as Reading.Read).value as FreezeFrame.Stored
        assertEquals(OxygenSensorLayout.TwoBanksOfFour, stored.oxygenSensors)
        assertEquals(Reading.Read(0.4), stored.values[LivePid.OxygenSensor3])
    }
}
