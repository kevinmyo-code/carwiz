package app.otto.obd

import app.otto.model.Vin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ReadyAdapterTest {
    private val vinReply = "0902" to "014\r0:490201314434\r1:47503030523535\r2:42313233343536"
    private val fullCar = obdLinkCx + vinReply + mapOf("03" to "43010133", "07" to "47010301", "0A" to "4A00", "0101" to "4101810775 04", "010C" to "410C1AF8")

    @Test
    fun scanReadsTheVinEveryKindOfCodeAndTheMonitors() = runTest {
        val outcome = FakeAdapter(backgroundScope, fullCar).oneScan()
        val scan = (outcome as ScanOutcome.Scanned).scan
        assertEquals(Reading.Read(Vin.parse("1D4GP00R55B123456")!!), scan.vin)
        assertEquals(Reading.Read(listOf(DtcCode.parse("P0133")!!)), scan.stored)
        assertEquals(Reading.Read(listOf(DtcCode.parse("P0301")!!)), scan.pending)
        assertEquals(Reading.Read(emptyList()), scan.permanent)
        assertEquals(true, (scan.readiness as Reading.Read).value.checkEngineLightOn)
        assertEquals("STN2120 v5.10.3", outcome.profile.stnIdentity)
    }

    @Test
    fun scanUsesTheProfileItIsGiven() = runTest {
        val known = AdapterProfile("ELM327 v2.1", null, AdapterSetting.entries.associateWith { SettingReply.Rejected })
        val adapter = FakeAdapter(backgroundScope, cheapClone)
        val outcome = adapter.oneScan(known = known)
        assertEquals(known, (outcome as ScanOutcome.Scanned).profile)
        assertEquals(listOf("ATZ"), adapter.sent.takeWhile { it != "ATI" })
    }

    @Test
    fun aScanAsksAgainForCodesTheCarCountsAndThenReadsTheirFrame() = runTest {
        val frame = mapOf("020200" to "4202000133", "020000" to "42000010000000", "020400" to "42040033")
        val adapter = FakeAdapter(backgroundScope, fullCar + frame, firstReplies = mapOf("03" to "NO DATA"))
        val scan = assertIs<ScanOutcome.Scanned>(adapter.oneScan()).scan
        assertEquals(Reading.Read(listOf(DtcCode.parse("P0133")!!)), scan.stored)
        assertIs<Reading.Read<FreezeFrame>>(scan.freezeFrame)
        assertEquals(2, adapter.sent.count { it == "03" })
    }

    @Test
    fun aReadThatFailsStaysAFailureInTheScan() = runTest {
        val replies = obdLinkCx + vinReply + mapOf("03" to "4300", "07" to "4700", "0A" to "NO DATA", "0101" to "CAN ERROR")
        val scan = (FakeAdapter(backgroundScope, replies).oneScan() as ScanOutcome.Scanned).scan
        assertEquals(Reading.NotRead.NoData, scan.permanent)
        assertEquals(Reading.NotRead.AdapterError("CAN ERROR"), scan.readiness)
    }

    @Test
    fun adapterThatNeverAnswersIsSilent() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx, delays = mapOf("ATZ" to 10.minutes))
        assertEquals(ScanOutcome.AdapterSilent, adapter.oneScan())
    }

    @Test
    fun adapterThatCannotReachTheCarIsNoCar() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx + ("0100" to "UNABLE TO CONNECT"))
        val noCar = assertIs<ScanOutcome.NoCar>(adapter.oneScan())
        assertTrue(noCar.profile.isStn)
    }

    @Test
    fun linkThatDropsMidScanIsLostNotTimedOut() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx + vinReply, dropsOn = "03")
        assertEquals(ScanOutcome.LinkLost, adapter.oneScan())
    }

    @Test
    fun linkThatDropsDuringSetUpIsLost() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx, dropsOn = "ATI")
        assertEquals(ScanOutcome.LinkLost, adapter.oneScan())
    }

    @Test
    fun aSecondScanOnTheReadyAdapterSkipsSetUpAndTheCarSearch() = runTest {
        val adapter = FakeAdapter(backgroundScope, fullCar)
        val outcomes = adapter.openAdapter { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            listOf(ready.scan(), ready.scan())
        }
        assertEquals(outcomes[0], outcomes[1])
        assertEquals(1, adapter.sent.count { it == "ATZ" })
        assertEquals(1, adapter.sent.count { it == "ATDPN" })
        assertEquals(2, adapter.sent.count { it == "03" })
    }

    @Test
    fun aCarNotFoundIsLookedForAgainOnTheNextScan() = runTest {
        val adapter = FakeAdapter(backgroundScope, fullCar + ("0100" to "UNABLE TO CONNECT"))
        val outcomes = adapter.openAdapter { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            val first = ready.scan()
            adapter.replies = fullCar
            listOf(first, ready.scan())
        }
        assertIs<ScanOutcome.NoCar>(outcomes[0])
        assertIs<ScanOutcome.Scanned>(outcomes[1])
        assertEquals(1, adapter.sent.count { it == "ATZ" })
    }

    @Test
    fun aScanDoesNotWaitForTheLiveRecordersSearchForAnEngineThatIsOff() = runTest {
        val liveCar = fullCar + ("0120" to "41208002B011") + ("0140" to "414040000000")
        val adapter = FakeAdapter(backgroundScope, liveCar + ("0100" to "SEARCHING...\rUNABLE TO CONNECT"), delays = mapOf("0100" to 10.seconds))
        adapter.openAdapter { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            coroutineScope {
                val recording = async { ready.supportedLive() }
                delay(1.seconds)
                adapter.replies = liveCar
                adapter.delays = emptyMap()
                val asked = testScheduler.currentTime
                assertIs<ScanOutcome.Scanned>(ready.scan())
                val waitedMs = testScheduler.currentTime - asked
                assertTrue(waitedMs < 2.seconds.inWholeMilliseconds, "the scan waited $waitedMs ms")
                assertIs<Reading.Read<LiveSupport>>(recording.await())
            }
        }
    }

    @Test
    fun aReadAfterOneThatNeverAnsweredStillGetsItsOwnReply() = runTest {
        val adapter = FakeAdapter(backgroundScope, fullCar, delays = mapOf("07" to 10.minutes))
        val (pending, permanent) = adapter.openAdapter { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            ready.codes(CodeKind.Pending) to ready.codes(CodeKind.Permanent)
        }
        assertEquals(Reading.NotRead.TimedOut, pending)
        assertEquals(Reading.Read(emptyList()), permanent)
    }

    @Test
    fun aProtocolReplyThatComesTooLateIsAskedForAgainByTheNextScan() = runTest {
        val adapter = FakeAdapter(backgroundScope, fullCar, delays = mapOf("ATDPN" to 10.seconds))
        adapter.openAdapter { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            assertEquals(Reading.NotRead.ProtocolUnknown, assertIs<ScanOutcome.Scanned>(ready.scan()).scan.stored)
            adapter.delays = emptyMap()
            assertEquals(Reading.Read(listOf(DtcCode.parse("P0133")!!)), assertIs<ScanOutcome.Scanned>(ready.scan()).scan.stored)
        }
    }

    @Test
    fun aCodeReadAsksForAProtocolThatIsNotKnownAndKeepsTheAnswer() = runTest {
        val adapter = FakeAdapter(backgroundScope, fullCar, delays = mapOf("ATDPN" to 10.seconds))
        adapter.openAdapter { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            assertIs<Reading.Read<Double>>(ready.live(LivePid.EngineSpeed))
            assertEquals(1, adapter.sent.count { it == "ATDPN" }, "a live value does not need the protocol")
            adapter.delays = emptyMap()
            repeat(2) { assertEquals(Reading.Read(listOf(DtcCode.parse("P0133")!!)), ready.codes(CodeKind.Stored)) }
            assertEquals(2, adapter.sent.count { it == "ATDPN" })
        }
    }

    private val carReads = listOf("0902", "03", "07", "0A", "0101", "0120")

    private suspend fun TestScope.scanAfterTheCarGoesQuiet(reply: String, delay: Duration = Duration.ZERO): List<ScanOutcome> {
        val adapter = FakeAdapter(backgroundScope, fullCar)
        return adapter.openAdapter { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            val first = ready.scan()
            adapter.replies = obdLinkCx + carReads.associateWith { reply }
            adapter.delays = carReads.associateWith { delay }
            listOf(first, ready.scan())
        }
    }

    private fun onlyThisAnswers(command: String, reply: String) = obdLinkCx + carReads.associateWith { "NO DATA" } + (command to reply)

    private fun CarScan.answered(): List<Reading<*>> = listOfNotNull(vin, stored, pending, permanent, readiness, odometer).filter { it != Reading.NotRead.NoData }

    @Test
    fun aFoundCarThatAnswersNoReadIsNoCarNotACleanScan() = runTest {
        val outcomes = scanAfterTheCarGoesQuiet("NO DATA")
        assertIs<ScanOutcome.Scanned>(outcomes[0])
        assertIs<ScanOutcome.NoCar>(outcomes[1])
    }

    @Test
    fun aFoundCarWhoseBusFailsOnEveryReadIsNoCar() = runTest {
        val filed = listOf("UNABLE TO CONNECT", "BUS INIT: ...ERROR", "CAN ERROR").filter { reply -> scanAfterTheCarGoesQuiet(reply)[1] !is ScanOutcome.NoCar }
        assertEquals(emptyList(), filed)
    }

    @Test
    fun aFoundCarThatLetsEveryReadTimeOutIsNoCar() = runTest {
        assertIs<ScanOutcome.NoCar>(scanAfterTheCarGoesQuiet("NO DATA", delay = 10.minutes)[1])
    }

    @Test
    fun aScanWhoseOnlyAnswerIsTheStoredCodesIsStillScanned() = runTest {
        val scan = assertIs<ScanOutcome.Scanned>(FakeAdapter(backgroundScope, onlyThisAnswers("03", "4300")).oneScan()).scan
        assertEquals(listOf<Reading<*>>(Reading.Read(emptyList<DtcCode>())), scan.answered())
    }

    @Test
    fun aScanWhoseOnlyAnswerIsTheVinIsStillScanned() = runTest {
        val scan = assertIs<ScanOutcome.Scanned>(FakeAdapter(backgroundScope, onlyThisAnswers(vinReply.first, vinReply.second)).oneScan()).scan
        assertEquals(listOf<Reading<*>>(scan.vin), scan.answered())
        assertIs<Reading.Read<*>>(scan.vin)
    }

    @Test
    fun aScanWhoseOnlyAnswerIsTheReadinessIsStillScanned() = runTest {
        val scan = assertIs<ScanOutcome.Scanned>(FakeAdapter(backgroundScope, onlyThisAnswers("0101", "4101810775 04")).oneScan()).scan
        assertEquals(listOf<Reading<*>>(scan.readiness), scan.answered())
        assertIs<Reading.Read<*>>(scan.readiness)
    }

    @Test
    fun theReadyAdapterNoticesWhenTheLinkClosesWhileIdle() = runTest {
        val adapter = FakeAdapter(backgroundScope, fullCar)
        adapter.openAdapter { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            val closed = async { ready.awaitClosed() }
            testScheduler.advanceUntilIdle()
            assertTrue(closed.isActive)
            adapter.drop()
            closed.await()
        }
    }
}
