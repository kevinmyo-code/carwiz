package app.otto.garage

import app.otto.obd.LogTopic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class PendingLogTest {
    private val at = Instant.parse("2026-12-21T09:30:00Z")
    private val pending = PendingLog(now = { at }, mostLines = 3).apply { collect(true) }

    @Test
    fun aBatchHoldsEachLineWithItsTimeAndTopicAndEmptiesTheLog() {
        pending.write(LogTopic.Ble, "connected to OBDII 00:1D:A5:68:98:8B")
        pending.write(LogTopic.Elm, "> ATZ")

        val batch = pending.take("batch-1")

        assertEquals(LogBatch("batch-1", listOf(LogLine(at, LogTopic.Ble, "connected to OBDII 00:1D:A5:68:98:8B"), LogLine(at, LogTopic.Elm, "> ATZ")), dropped = 0), batch)
        assertNull(pending.take("batch-2"))
    }

    @Test
    fun callLinesStayOut() {
        pending.write(LogTopic.Voice, "user said: my VIN is on the dash")

        assertNull(pending.take("batch-1"))
    }

    @Test
    fun theDevicesThatASearchSeesStayOut() {
        pending.write(LogTopic.Nearby, "seen 4C:11:AE:20:7B:01 Sam's headphones")

        assertNull(pending.take("batch-1"))
    }

    @Test
    fun aVinLikeWordKeepsItsFirstElevenCharacters() {
        pending.write(LogTopic.Garage, "decoded 1hgcm82633a004352, then 1HGCM82633A004352.")

        assertEquals("decoded 1hgcm82633a******, then 1HGCM82633A******.", pending.take("batch-1")?.lines?.single()?.text)
    }

    @Test
    fun adapterRepliesThatOnlyLookLongAreKept() {
        val reply = "< 7E8 10 14 49 02 01 31 48 47 SEARCHING... 0123456789012345678"
        pending.write(LogTopic.Elm, reply)

        assertEquals(reply, pending.take("batch-1")?.lines?.single()?.text)
    }

    @Test
    fun aLongLineIsCutToWhatTheServerTakesAndANulByteIsShown() {
        pending.write(LogTopic.Elm, "< \u0000" + "4".repeat(400))

        assertEquals("< \\0" + "4".repeat(PendingLog.LINE_CHARS - 4), pending.take("batch-1")?.lines?.single()?.text)
    }

    @Test
    fun aFullLogKeepsTheNewestLinesAndCountsTheRest() {
        (1..5).forEach { pending.write(LogTopic.Scan, "line $it") }

        val batch = pending.take("batch-1")

        assertEquals(listOf("line 3", "line 4", "line 5"), batch?.lines?.map { it.text })
        assertEquals(2, batch?.dropped)
        pending.write(LogTopic.Scan, "line 6")
        assertEquals(0, pending.take("batch-2")?.dropped)
    }

    @Test
    fun turningItOffForgetsWhatItHeldAndCollectsNothingUntilItIsOnAgain() {
        pending.write(LogTopic.Live, "drive watch started")

        pending.collect(false)
        pending.write(LogTopic.Live, "drive watch stopped")
        assertNull(pending.take("batch-1"))

        pending.collect(true)
        pending.write(LogTopic.Live, "drive watch started again")
        assertEquals(listOf("drive watch started again"), pending.take("batch-2")?.lines?.map { it.text })
    }

    @Test
    fun aNewLogCollectsNothingUntilItIsTurnedOn() {
        val fresh = PendingLog(now = { at })
        fresh.write(LogTopic.Ble, "scan started")

        assertNull(fresh.take("batch-1"))
    }
}
