package app.otto.garage

import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class SealedReportsTest {
    private val pdf = "%PDF-1.4\n%%EOF\n".encodeToByteArray()
    private val asked = mutableListOf<String>()
    private val logged = mutableListOf<String>()

    private fun reports(answer: SealAnswer) = SealedReports(
        object : ReportSealer {
            override val checkPage = "https://otto.test/report"

            override suspend fun seal(sha256: String): SealAnswer = answer.also { asked += sha256 }
        },
        sha256 = { byteArrayOf(0x0F, it.size.toByte()) },
        DebugLog { _, message -> logged += message },
    )

    @Test
    fun theSealIsTheLastLineAndEveryByteOfTheReportStays() = runTest {
        val sealed = reports(SealAnswer.Sealed(ReportSeal.of("eyJh--0f")!!)).sealed(pdf)
        assertEquals("%PDF-1.4\n%%EOF\n\n%OTTO-SEAL eyJh--0f\n", sealed?.decodeToString())
        assertEquals(listOf("0f0f"), asked)
    }

    @Test
    fun aReportThatWasNotSealedIsNoReportAndTheLogSaysWhy() = runTest {
        assertNull(reports(SealAnswer.NotSealed("the backend answered 404 to a report")).sealed(pdf))
        assertContains(logged.single(), "404")
    }

    @Test
    fun aSealThatWouldBreakTheLineIsNoSeal() {
        listOf("", "two words", "two\nlines", "é", "x".repeat(1_001)).forEach { assertNull(ReportSeal.of(it), it) }
    }
}
