package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class OutsideAirReadTest {
    private val car = obdLinkCx + mapOf(
        "0120" to "412000002001",
        "0140" to "414004000000",
        "0133" to "413365",
        "0146" to "41461E",
    )

    private suspend fun TestScope.scanned(replies: Map<String, String>, lines: MutableList<String> = mutableListOf()): Pair<CarScan, List<String>> {
        val adapter = FakeAdapter(backgroundScope, replies)
        val outcome = adapter.oneScan(log = { _, message -> lines += message })
        return assertIs<ScanOutcome.Scanned>(outcome).scan to adapter.sent
    }

    @Test
    fun aScanReadsTheOutsideTemperatureAndTheAirPressure() = runTest {
        assertEquals(OutsideAir(celsius = -10.0, pressureKpa = 101.0), scanned(car).first.outside)
    }

    @Test
    fun aReadingTheCarDoesNotSupportIsAbsentAndNeverAsked() = runTest {
        val (pressureOnly, sentToPressureOnly) = scanned(car + ("0120" to "412000002000"))
        assertEquals(OutsideAir(pressureKpa = 101.0), pressureOnly.outside)
        assertTrue("0146" !in sentToPressureOnly, sentToPressureOnly.toString())

        val (neither, sentToNeither) = scanned(car + ("0120" to "412000000000"))
        assertNull(neither.outside)
        assertTrue("0133" !in sentToNeither && "0146" !in sentToNeither, sentToNeither.toString())
    }

    @Test
    fun aSilentOrDamagedAnswerIsAbsentAndTheRestOfTheScanStands() = runTest {
        listOf("NO DATA", "4133", "?").forEach { answer ->
            assertEquals(OutsideAir(celsius = -10.0), scanned(car + ("0133" to answer)).first.outside, answer)
        }
        assertNull(scanned(car + mapOf("0133" to "NO DATA", "0146" to "NO DATA")).first.outside)
    }

    @Test
    fun aCarThatAnswersNothingButTheOutsideAirIsStillNoCar() {
        val silent = Reading.NotRead.NoData
        val scan = CarScan(silent, silent, silent, silent, silent, silent, outside = OutsideAir(20.0, 101.0))
        assertTrue(scan.carAnsweredNothing)
    }

    @Test
    fun theReadingsAreLoggedWithoutTheirValues() = runTest {
        val lines = mutableListOf<String>()
        scanned(car, lines)
        assertTrue("read outside air: temperature true, pressure true" in lines, lines.joinToString("\n"))
        assertTrue(lines.none { "413365" in it || "41461E" in it }, lines.joinToString("\n"))
    }
}
