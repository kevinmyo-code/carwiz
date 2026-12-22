package app.otto.ui

import app.otto.garage.ReportSeal
import app.otto.garage.ReportSealer
import app.otto.garage.SealAnswer
import app.otto.garage.SealedReports
import app.otto.obd.DebugLog
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class HistoryReportTest {
    private val page = PrintedHistory("Car history report", "2018 GTI", listOf("VIN not shown"), leftOut = null, sections = emptyList(), table = null)
    private val claims = SealClaims(sealed = "Sealed by Otto.", notSealed = "Not sealed.")
    private val asked = mutableListOf<String>()

    private suspend fun report(answer: SealAnswer): HistoryReport {
        val sealer = object : ReportSealer {
            override val checkPage = "https://otto.test/report"

            override suspend fun seal(sha256: String) = answer.also { asked += sha256 }
        }
        val reports = SealedReports(sealer, { MessageDigest.getInstance("SHA-256").digest(it) }, DebugLog.Off)
        return historyReport(page, reports, claims) { "PDF ${it.seal}".encodeToByteArray() }
    }

    @Test
    fun aSealedReportSaysSoAndEndsWithTheSealOfEverythingBeforeIt() = runTest {
        val report = report(SealAnswer.Sealed(checkNotNull(ReportSeal.of("eyJh--0f"))))
        assertTrue(report.sealed)
        assertEquals("PDF Sealed by Otto.\n%OTTO-SEAL eyJh--0f\n", report.pdf.decodeToString())
        assertEquals(MessageDigest.getInstance("SHA-256").digest("PDF Sealed by Otto.".encodeToByteArray()).toHexString(), asked.single())
    }

    @Test
    fun aReportWithNoSealNeverClaimsOne() = runTest {
        val report = report(SealAnswer.NotSealed("no connection"))
        assertFalse(report.sealed)
        assertEquals("PDF Not sealed.", report.pdf.decodeToString())
    }
}
