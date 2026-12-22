package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull

private const val vinReply = "014\r0:490201314434\r1:47503030523535\r2:42313233343536"

class ScanLogTest {
    private val lines = mutableListOf<String>()
    private val log = DebugLog { topic, message -> lines += "${topic.tag} $message" }

    private suspend fun TestScope.scan(replies: Map<String, String>, delays: Map<String, Duration> = emptyMap(), dropsOn: String? = null) =
        FakeAdapter(backgroundScope, replies, delays, dropsOn = dropsOn).oneScan(log = log, time = testScheduler.timeSource)

    @Test
    fun everyCommandAndItsRawReplyAreLoggedWithTheTimeItTook() = runTest {
        scan(obdLinkCx + ("03" to "43010133"), delays = mapOf("03" to 250.milliseconds))
        assertContains(lines, "Otto/Elm > ATZ")
        assertContains(lines, "Otto/Elm < \\r\\rELM327 v1.4b\\r\\r (0 ms)")
        assertContains(lines, "Otto/Elm > 03")
        assertContains(lines, "Otto/Elm < 43010133\\r\\r (250 ms)")
    }

    @Test
    fun theVinReplyIsLoggedWithoutItsBytes() = runTest {
        scan(obdLinkCx + ("0902" to vinReply), delays = mapOf("0902" to 120.milliseconds))
        assertContains(lines, "Otto/Elm > 0902")
        assertContains(lines, "Otto/Elm < VIN reply hidden, 54 characters (120 ms)")
        assertTrue(lines.none { "490201" in it || "47503030523535" in it }, lines.joinToString("\n"))
    }

    @Test
    fun aLateVinReplyIsHiddenToo() = runTest {
        scan(obdLinkCx + ("0902" to vinReply), delays = mapOf("0902" to 5_500.milliseconds))
        assertContains(lines, "Otto/Elm < late VIN reply hidden, 54 characters")
        assertTrue(lines.none { "490201" in it || "47503030523535" in it }, lines.joinToString("\n"))
    }

    @Test
    fun theVinReplyOfACancelledReadIsHiddenToo() = runTest {
        speedReadAfterACancelledVinRead(FakeAdapter(backgroundScope, vinAndSpeed, mapOf("0902" to 400.milliseconds)))
        assertContains(lines, "Otto/Elm < late VIN reply hidden, 54 characters")
        assertTrue(lines.none { "490201" in it || "47503030523535" in it }, lines.joinToString("\n"))
    }

    @Test
    fun aVinReplyThatComesAsTheAnswerToTheNextCommandIsHiddenToo() = runTest {
        val takes = mapOf("0902" to 3_500.milliseconds, "010D" to 4_000.milliseconds)
        speedReadAfterACancelledVinRead(FakeAdapter(backgroundScope, vinAndSpeed, takes, stopsWhenInterrupted = false))
        assertTrue(lines.any { "VIN reply hidden, 54 characters" in it }, lines.joinToString("\n"))
        assertTrue(lines.none { "490201" in it || "47503030523535" in it }, lines.joinToString("\n"))
    }

    private val vinAndSpeed = obdLinkCx + mapOf("0902" to vinReply, "010D" to "410D00")

    private suspend fun TestScope.speedReadAfterACancelledVinRead(adapter: FakeAdapter) =
        adapter.elm327(log, testScheduler.timeSource) {
            val car = (startUp() as StartUp.Ready).car
            withTimeoutOrNull(100.milliseconds) { car.vin() }
            car.live(LivePid.VehicleSpeed)
        }

    @Test
    fun theReadVinIsNotLoggedEvenMasked() = runTest {
        scan(obdLinkCx + ("0902" to vinReply))
        assertContains(lines, "Otto/Elm read VIN: Read")
        assertTrue(lines.none { "VIN ending" in it || "3456" in it }, lines.joinToString("\n"))
    }

    @Test
    fun aCommandWithNoReplyIsLoggedWithItsWait() = runTest {
        scan(obdLinkCx, delays = mapOf("0902" to 10.minutes))
        assertContains(lines, "Otto/Elm < no reply after 5000 ms")
    }

    @Test
    fun aNudgeIsLoggedOnlyWhenTheAdapterDoesNotAnswer() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx)
        adapter.openAdapter(log = log, time = testScheduler.timeSource) { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            lines.clear()
            ready.nudge()
            assertEquals(emptyList(), lines)
            adapter.delays = mapOf("ATI" to 10.minutes)
            ready.nudge()
            assertEquals(listOf("Otto/Elm < no reply to ATI after 2000 ms"), lines)
        }
        assertEquals(3, adapter.sent.count { it == "ATI" })
    }

    @Test
    fun startUpLogsTheAdapterProfileAndTheProtocol() = runTest {
        scan(cheapClone)
        assertContains(lines, "Otto/Elm profile identity=ELM327 v2.1 stn=null accepted=EchoOff,SpacesOff,HeadersOff,AutomaticProtocol")
        assertContains(lines, "Otto/Elm protocol Can11Bit500k")
    }

    @Test
    fun eachReadLogsWhatItGot() = runTest {
        scan(obdLinkCx + mapOf("03" to "43010133", "07" to "NO DATA", "0101" to "41 01 zz"))
        assertContains(lines, "Otto/Elm read Stored codes: Read(value=[DtcCode(value=P0133)])")
        assertContains(lines, "Otto/Elm read Pending codes: NoData")
        assertContains(lines, "Otto/Elm read readiness: Garbled")
    }

    @Test
    fun noCarAndALostLinkAreLogged() = runTest {
        scan(obdLinkCx + ("0100" to "UNABLE TO CONNECT"))
        assertContains(lines, "Otto/Elm no car: AdapterError(message=UNABLE TO CONNECT)")
        lines.clear()
        scan(obdLinkCx, dropsOn = "03")
        assertTrue(lines.last() == "Otto/Elm link closed", lines.joinToString("\n"))
    }
}
