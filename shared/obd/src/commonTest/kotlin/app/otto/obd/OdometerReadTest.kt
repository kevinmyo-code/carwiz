package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class OdometerReadTest {
    private val rangesUpToTheOdometer = mapOf(
        "0120" to "412000000001",
        "0140" to "414000000001",
        "0160" to "416000000001",
        "0180" to "418000000001",
        "01A0" to "41A004000000",
    )
    private val car = obdLinkCx + rangesUpToTheOdometer + ("01A6" to "41A60012D687")

    private suspend fun TestScope.odometer(replies: Map<String, String>): Pair<Reading<CarOdometer>, List<String>> {
        val adapter = FakeAdapter(backgroundScope, replies)
        val read = adapter.elm327 { (startUp() as StartUp.Ready).car.odometer() }
        return read to adapter.sent
    }

    @Test
    fun aCarThatSupportsTheOdometerGivesItInKilometres() = runTest {
        assertEquals(Reading.Read(CarOdometer.Kilometres(123_456.7)), odometer(car).first)
    }

    @Test
    fun aBitmapWithoutTheOdometerMeansNotSupportedAndTheOdometerIsNeverAsked() = runTest {
        val (read, sent) = odometer(car + ("01A0" to "41A000000000"))
        assertEquals(Reading.Read(CarOdometer.NotSupported), read)
        assertTrue("01A6" !in sent)
    }

    @Test
    fun aCarWithoutTheOdometerRangeMeansNotSupportedAndTheRangeIsNeverAsked() = runTest {
        val (read, sent) = odometer(car + ("0180" to "418000000000"))
        assertEquals(Reading.Read(CarOdometer.NotSupported), read)
        assertTrue("01A0" !in sent)
        assertTrue("01A6" !in sent)
    }

    @Test
    fun noDataForTheOdometerIsAFailedReadNotZero() = runTest {
        assertEquals(Reading.NotRead.NoData, odometer(car + ("01A6" to "NO DATA")).first)
    }

    @Test
    fun aShortOdometerReplyIsGarbled() = runTest {
        assertEquals(Reading.NotRead.Garbled, odometer(car + ("01A6" to "41A60012")).first)
    }

    @Test
    fun aRangeTheCarClaimsAndDoesNotAnswerFailsTheRead() = runTest {
        assertEquals(Reading.NotRead.NoData, odometer(car + ("01A0" to "NO DATA")).first)
    }

    @Test
    fun whenSeveralControlUnitsAnswerTheFirstAnswerCounts() = runTest {
        val twoUnits = car + ("01A6" to "41A60012D687\r41A600000064")
        assertEquals(Reading.Read(CarOdometer.Kilometres(123_456.7)), odometer(twoUnits).first)
    }

    @Test
    fun theLargestReplyIsNotReadAsANegativeNumber() = runTest {
        assertEquals(Reading.Read(CarOdometer.Kilometres(429_496_729.5)), odometer(car + ("01A6" to "41A6FFFFFFFF")).first)
    }

    @Test
    fun aScanReadsTheOdometerToo() = runTest {
        val scanned = assertIs<ScanOutcome.Scanned>(FakeAdapter(backgroundScope, car).oneScan())
        assertEquals(Reading.Read(CarOdometer.Kilometres(123_456.7)), scanned.scan.odometer)
    }

    @Test
    fun anOpenAdapterReadsTheOdometerOfTheCarItFound() = runTest {
        val adapter = FakeAdapter(backgroundScope, car)
        val read = adapter.openAdapter { start -> (start as AdapterStart.Open).adapter.odometer() }
        assertEquals(Reading.Read(CarOdometer.Kilometres(123_456.7)), read)
    }

    @Test
    fun theOdometerReadingIsLoggedWithoutItsValue() = runTest {
        val lines = mutableListOf<String>()
        FakeAdapter(backgroundScope, car).elm327(log = { _, message -> lines += message }) { (startUp() as StartUp.Ready).car.odometer() }
        assertTrue("read odometer: Read(Kilometres)" in lines, lines.joinToString("\n"))
        assertTrue(lines.none { "0012D687" in it || "123456" in it || "123,456" in it }, lines.joinToString("\n"))
    }
}
