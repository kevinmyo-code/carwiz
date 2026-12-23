package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SinceCodesClearedReadTest {
    private val car = obdLinkCx + mapOf(
        "0120" to "412000018001",
        "0130" to "413003",
        "0131" to "4131000C",
    )

    private suspend fun TestScope.sinceCleared(replies: Map<String, String>): Pair<SinceCodesCleared, List<String>> {
        val adapter = FakeAdapter(backgroundScope, replies)
        val read = adapter.elm327 { (startUp() as StartUp.Ready).car.sinceCodesCleared() }
        return read to adapter.sent
    }

    @Test
    fun aCarThatSupportsBothGivesWarmUpsAndKilometresSinceTheCodesWereCleared() = runTest {
        assertEquals(SinceCodesCleared(warmUps = Reading.Read(ClearedCount(3, atLeast = false)), kilometres = Reading.Read(ClearedCount(12, atLeast = false))), sinceCleared(car).first)
    }

    @Test
    fun theDistanceIsTwoBytesHighByteFirstAndItsCapMeansAtLeast() = runTest {
        assertEquals(Reading.Read(ClearedCount(300, atLeast = false)), sinceCleared(car + ("0131" to "4131012C")).first.kilometres)
        assertEquals(Reading.Read(ClearedCount(65_535, atLeast = true)), sinceCleared(car + ("0131" to "4131FFFF")).first.kilometres)
    }

    @Test
    fun theWarmUpsAreOneByteAndTheirCapMeansAtLeast() = runTest {
        assertEquals(Reading.Read(ClearedCount(255, atLeast = true)), sinceCleared(car + ("0130" to "4130FF")).first.warmUps)
    }

    private suspend fun TestScope.countsFrom(vararg answers: Pair<String, String>): List<Int?> =
        sinceCleared(car + answers).first.let { read -> listOf(read.warmUps, read.kilometres).map { (it as? Reading.Read)?.value?.value } }

    @Test
    fun aCountAtItsCapGivesWayToAnotherComputersCount() = runTest {
        assertEquals(listOf<Int?>(3, 5), countsFrom("0130" to "4130FF\r413003", "0131" to "4131FFFF\r41310005"))
        assertEquals(listOf<Int?>(3, 5), countsFrom("0130" to "413003\r4130FF", "0131" to "41310005\r4131FFFF"))
        assertEquals(listOf<Int?>(255, 65_535), countsFrom("0130" to "4130FF\r4130FF", "0131" to "4131FFFF\r4131FFFF"))
    }

    @Test
    fun aComputerThatSaysZeroBesideACountAtItsCapProvesNoClear() = runTest {
        assertEquals(listOf<Int?>(255, 65_535), countsFrom("0130" to "4130FF\r413000", "0131" to "4131FFFF\r41310000"))
    }

    @Test
    fun ofTwoCountsBelowTheCapTheFirstIsKept() = runTest {
        assertEquals(listOf<Int?>(200, 30_000), countsFrom("0130" to "4130C8\r413003", "0131" to "41317530\r41310005"))
    }

    @Test
    fun aCarThatDoesNotSupportThemGivesNoDataNotZeroAndIsNeverAsked() = runTest {
        val (read, sent) = sinceCleared(car + ("0120" to "412000000001"))
        assertEquals(SinceCodesCleared(warmUps = Reading.NotRead.NoData, kilometres = Reading.NotRead.NoData), read)
        assertTrue("0130" !in sent && "0131" !in sent, sent.toString())
    }

    @Test
    fun aCarWithoutTheSecondRangeGivesNoDataAndTheRangeIsNeverAsked() = runTest {
        val (read, sent) = sinceCleared(car + ("0100" to "4100BE3FA812"))
        assertEquals(SinceCodesCleared(warmUps = Reading.NotRead.NoData, kilometres = Reading.NotRead.NoData), read)
        assertTrue("0120" !in sent, sent.toString())
    }

    @Test
    fun aCarThatSupportsOnlyTheWarmUpsGivesNoDataForTheDistance() = runTest {
        val read = sinceCleared(car + ("0120" to "412000010001")).first
        assertEquals(SinceCodesCleared(warmUps = Reading.Read(ClearedCount(3, atLeast = false)), kilometres = Reading.NotRead.NoData), read)
    }

    @Test
    fun noDataForAClaimedPidIsAFailedReadNotZero() = runTest {
        assertEquals(Reading.NotRead.NoData, sinceCleared(car + ("0131" to "NO DATA")).first.kilometres)
    }

    @Test
    fun aShortDistanceReplyIsGarbled() = runTest {
        assertEquals(Reading.NotRead.Garbled, sinceCleared(car + ("0131" to "413100")).first.kilometres)
    }

    @Test
    fun aRangeTheCarDoesNotAnswerFailsBothReads() = runTest {
        assertEquals(
            SinceCodesCleared(warmUps = Reading.NotRead.NoData, kilometres = Reading.NotRead.NoData),
            sinceCleared(car + ("0120" to "NO DATA")).first,
        )
    }

    @Test
    fun aScanAskedForThemCarriesThemWithTheOtherReads() = runTest {
        val adapter = FakeAdapter(backgroundScope, car)
        val scanned = adapter.openAdapter { start -> (start as AdapterStart.Open).adapter.scan(ScanAsks(sinceCleared = SinceClearedAsk.Read)) }
        assertEquals(SinceCodesCleared(warmUps = Reading.Read(ClearedCount(3, atLeast = false)), kilometres = Reading.Read(ClearedCount(12, atLeast = false))), assertIs<ScanOutcome.Scanned>(scanned).scan.sinceCleared)
    }

    @Test
    fun aUsualScanReadsOnlyTheDistance() = runTest {
        val adapter = FakeAdapter(backgroundScope, car)
        val scanned = assertIs<ScanOutcome.Scanned>(adapter.oneScan())
        assertNull(scanned.scan.sinceCleared)
        assertEquals(KilometresCounted(12, computers = 1), scanned.scan.kilometresCounted)
        assertTrue("0130" !in adapter.sent, adapter.sent.toString())
    }

    private suspend fun TestScope.counted(replies: Map<String, String>): KilometresCounted? =
        assertIs<ScanOutcome.Scanned>(FakeAdapter(backgroundScope, car + replies).oneScan()).scan.kilometresCounted

    @Test
    fun whenSeveralControlUnitsCountTheHighestDistanceCounts() = runTest {
        assertEquals(KilometresCounted(300, computers = 2), counted(mapOf("0131" to "4131000C\r4131012C")))
        assertEquals(KilometresCounted(300, computers = 2), counted(mapOf("0131" to "4131012C\r4131000C")))
        assertEquals(KilometresCounted(300, computers = 1), counted(mapOf("0131" to "4131FFFF\r4131012C")))
    }

    @Test
    fun aCountAtItsCapOrNotReadIsNoCount() = runTest {
        assertNull(counted(mapOf("0131" to "4131FFFF")))
        assertNull(counted(mapOf("0131" to "NO DATA")))
        assertNull(counted(mapOf("0131" to "4131000C\r41310<DATA ERROR")))
        assertNull(counted(mapOf("0120" to "412000000001")))
    }

    @Test
    fun aCarThatSharesItsOdometerIsNotAskedForTheDistance() = runTest {
        val ranges = mapOf("0120" to "412000018001", "0140" to "414000000001", "0160" to "416000000001", "0180" to "418000000001", "01A0" to "41A004000000")
        val adapter = FakeAdapter(backgroundScope, car + ranges + ("01A6" to "41A60012D687"))
        assertNull(assertIs<ScanOutcome.Scanned>(adapter.oneScan()).scan.kilometresCounted)
        assertTrue("0131" !in adapter.sent, adapter.sent.toString())
        assertEquals(KilometresCounted(12, computers = 1), counted(ranges + ("01A6" to "41A600000000")))
    }

    @Test
    fun theReadIsLoggedWithoutItsValuesOrRawReplies() = runTest {
        val lines = mutableListOf<String>()
        FakeAdapter(backgroundScope, car).elm327(log = { _, message -> lines += message }) { (startUp() as StartUp.Ready).car.sinceCodesCleared() }
        assertTrue("read since codes cleared: warm-ups Read, kilometres Read" in lines, lines.joinToString("\n"))
        FakeAdapter(backgroundScope, car).openAdapter(log = { _, message -> lines += message }) { start -> (start as AdapterStart.Open).adapter.scan() }
        assertTrue("read distance count: from 1 computers" in lines, lines.joinToString("\n"))
        assertTrue(lines.none { "413003" in it || "4131000C" in it || "ClearedCount" in it }, lines.joinToString("\n"))
    }
}
