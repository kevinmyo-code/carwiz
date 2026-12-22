package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class DamagedReplyTest {
    private val engineHasFour = "00A\r0:430401330420\r1:03000171000000"
    private val engineLostALine = "00A\r0:430401330420"
    private val gearboxHasNone = "4300"
    private val fourCodes = codes("P0133", "P0420", "P0300", "P0171")
    private val countsNone = "0101" to "410100076500"
    private val countsOne = "0101" to "410181076500"
    private val countsTwo = "0101" to "410182076500"

    private fun codes(vararg text: String) = Reading.Read(text.map { DtcCode.parse(it)!! })

    private suspend fun <T> TestScope.read(vararg replies: Pair<String, String>, read: suspend Car.() -> T): T =
        FakeAdapter(backgroundScope, obdLinkCx + replies).elm327 { (startUp() as StartUp.Ready).car.read() }

    private suspend fun TestScope.stored(vararg replies: Pair<String, String>) = read(*replies) { codes(CodeKind.Stored) }

    private suspend fun TestScope.storedAfterAFirst(first: String, vararg replies: Pair<String, String>): Pair<Reading<List<DtcCode>>, Int> {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx + replies, firstReplies = mapOf("03" to first))
        val read = adapter.elm327 { (startUp() as StartUp.Ready).car.codes(CodeKind.Stored) }
        return read to adapter.sent.count { it == "03" }
    }

    @Test
    fun theWholeAnswerOfOneComputerIsReadWhenAnotherHasNoCodes() = runTest {
        assertEquals(fourCodes, stored("03" to "$engineHasFour\r$gearboxHasNone"))
    }

    @Test
    fun anAnswerThatLostALineIsNotReadWhenAnotherComputerHasNoCodes() = runTest {
        assertEquals(Reading.NotRead.Garbled, stored("03" to "$engineLostALine\r$gearboxHasNone"))
    }

    @Test
    fun anAnswerThatLostItsFirstLineIsNotReadWhenAnotherComputerHasNoCodes() = runTest {
        assertEquals(Reading.NotRead.Garbled, stored("03" to "1:03000171000000\r$gearboxHasNone"))
    }

    @Test
    fun anAnswerCutByAFullBufferIsNotReadWhenAnotherComputerHasNoCodes() = runTest {
        assertEquals(Reading.NotRead.Garbled, stored("03" to "$gearboxHasNone\r$engineLostALine\rBUFFER FULL"))
    }

    @Test
    fun aLineWithADataErrorIsNotReadWhenAnotherComputerHasNoCodes() = runTest {
        assertEquals(Reading.NotRead.Garbled, stored("03" to "43010133<DATA ERROR\r$gearboxHasNone"))
    }

    @Test
    fun aComputerThatAsksForMoreTimeIsNotReadWhenAnotherComputerHasNoCodes() = runTest {
        assertEquals(Reading.NotRead.Garbled, stored("03" to "7F0378\r$gearboxHasNone"))
    }

    @Test
    fun anAnswerShorterThanItsOwnCountIsNotRead() = runTest {
        assertEquals(Reading.NotRead.Garbled, stored("03" to "43020133\r$gearboxHasNone"))
    }

    @Test
    fun aNulByteInAnAnswerIsDropped() = runTest {
        assertEquals(codes("P0133"), stored("03" to "\u00004301\u00000133\r$gearboxHasNone"))
    }

    @Test
    fun twoComputersWhoseLinesCrossKeepTheirOwnCodes() = runTest {
        val crossed = "00A\r0:430401330420\r008\r0:430307000741\r1:07500000000000\r1:03000171000000"
        val read = assertIs<Reading.Read<List<DtcCode>>>(stored("03" to crossed))
        assertEquals((fourCodes.value + codes("P0700", "P0741", "P0750").value).toSet(), read.value.toSet())
    }

    @Test
    fun aComputerThatFinishesFirstDoesNotTakeALineOfTheOther() = runTest {
        val crossed = "010\r0:430701330420\r00A\r0:430407000741\r1:07500755000000\r1:03000171030103\r2:02030300000000"
        val sevenCodes = codes("P0133", "P0420", "P0300", "P0171", "P0301", "P0302", "P0303")
        val read = assertIs<Reading.Read<List<DtcCode>>>(stored("03" to crossed))
        assertEquals((sevenCodes.value + codes("P0700", "P0741", "P0750", "P0755").value).toSet(), read.value.toSet())
    }

    @Test
    fun aRefusalByOneComputerLeavesTheCodesOfAnotherRead() = runTest {
        assertEquals(codes("P0420"), read("0A" to "7F0A11\r4A010420") { codes(CodeKind.Permanent) })
    }

    @Test
    fun pendingCodesAndReadinessAreNotReadFromADamagedReply() = runTest {
        assertEquals(Reading.NotRead.Garbled, read("07" to "7F0778\r4700") { codes(CodeKind.Pending) })
        assertEquals(Reading.NotRead.Garbled, read("0101" to "4101810<DATA ERROR\r410100076500") { readiness() })
    }

    @Test
    fun bytesOfAnotherAnswerAfterAWholeOneAreNotDamage() = runTest {
        val readiness = read("ATDPN" to "A3", "0101" to "410181076500D4486B18\r4B00") { readiness() }
        assertEquals(1, assertIs<Reading.Read<Readiness>>(readiness).value.storedCodeCount)
    }

    @Test
    fun aDamagedAnswerIsAskedForAgain() = runTest {
        assertEquals(fourCodes to 2, storedAfterAFirst("$engineLostALine\r$gearboxHasNone", "03" to "$engineHasFour\r$gearboxHasNone"))
    }

    @Test
    fun codesTheCarCountsButDoesNotListAreAskedForAgain() = runTest {
        assertEquals(codes("P0133") to 2, storedAfterAFirst(gearboxHasNone, "03" to "43010133\r$gearboxHasNone", countsOne))
    }

    @Test
    fun codesTheCarCountsAreAskedForAgainAfterNoData() = runTest {
        assertEquals(codes("P0133") to 2, storedAfterAFirst("NO DATA", "03" to "43010133", countsOne))
    }

    @Test
    fun aCleanAnswerThatComesOneRequestLateDoesNotHideTheCodes() = runTest {
        val kLineCar = obdLinkCx + mapOf("ATDPN" to "A3", "ATPC" to "OK", "0902" to "NO DATA", "03" to "43013304200000", "0101" to "410102076100")
        val adapter = FakeAdapter(backgroundScope, kLineCar, firstReplies = mapOf("03" to "NO DATA", "0101" to "43000000000000"))
        val read = adapter.elm327 {
            val car = (startUp() as StartUp.Ready).car
            car.vin()
            car.codes(CodeKind.Stored)
        }
        assertEquals(codes("P0133", "P0420"), read)
    }

    @Test
    fun anEmptyListIsNotReadWhileTheCarCountsACode() = runTest {
        assertEquals(Reading.NotRead.Garbled, stored("03" to gearboxHasNone, countsOne))
    }

    @Test
    fun aDamagedReplyStandsWhenItHoldsAsManyCodesAsTheCarCounts() = runTest {
        assertEquals(codes("P0133"), stored("03" to "7F0378\r43010133", countsOne))
        assertEquals(codes(), stored("03" to "7F0378\r$gearboxHasNone", countsNone))
    }

    @Test
    fun aListThatComesBackTheSameStandsEvenWhenTheCarCountsMore() = runTest {
        assertEquals(codes("P0133"), stored("03" to "43010133", countsTwo))
    }

    @Test
    fun aListAsLongAsTheCountIsAskedForOnce() = runTest {
        assertEquals(codes("P0700") to 1, storedAfterAFirst("43010700\r43010700", "03" to gearboxHasNone, countsTwo))
    }
}
