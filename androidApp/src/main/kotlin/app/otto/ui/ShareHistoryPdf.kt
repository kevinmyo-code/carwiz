package app.otto.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.otto.OttoApplication
import app.otto.R
import app.otto.garage.SealedReports

class HistorySharing(val pdf: suspend (PrintedHistory) -> PdfOutcome, val spreadsheet: suspend (String) -> PdfOutcome)

@Composable
fun rememberHistorySharing(carName: String): HistorySharing {
    val context = LocalContext.current
    return remember(context, carName) {
        HistorySharing(
            pdf = { page -> shareHistoryPdf(context, carName, page, (context.applicationContext as OttoApplication).sealedReports) },
            spreadsheet = { csv -> shareSpreadsheet(context, carName, csv) },
        )
    }
}

private suspend fun shareHistoryPdf(context: Context, carName: String, page: PrintedHistory, reports: SealedReports): PdfOutcome {
    var sealed = false
    val shared = shareFile(context, names(context, carName, R.string.share_pdf_name), PDF) {
        val claims = SealClaims(context.getString(R.string.share_sealed, reports.checkPage), context.getString(R.string.share_not_sealed))
        historyReport(page, reports, claims) { pdfBytes(context, it) }.also { sealed = it.sealed }.pdf
    }
    return if (shared == PdfOutcome.Shared && !sealed) PdfOutcome.SharedWithoutSeal else shared
}

class SealClaims(val sealed: String, val notSealed: String)

class HistoryReport(val pdf: ByteArray, val sealed: Boolean)

suspend fun historyReport(page: PrintedHistory, reports: SealedReports, claims: SealClaims, render: (PrintedHistory) -> ByteArray): HistoryReport =
    reports.sealed(render(page.copy(seal = claims.sealed)))?.let { HistoryReport(it, sealed = true) }
        ?: HistoryReport(render(page.copy(seal = claims.notSealed)), sealed = false)

private suspend fun shareSpreadsheet(context: Context, carName: String, csv: String): PdfOutcome =
    shareFile(context, names(context, carName, R.string.share_spreadsheet_name), CSV) { csv.encodeToByteArray() }

private fun names(context: Context, carName: String, file: Int) = PdfNames(
    file = context.getString(file, carName),
    subject = context.getString(R.string.share_pdf_subject, carName),
    chooser = context.getString(R.string.share_history),
)

private fun pdfBytes(context: Context, page: PrintedHistory): ByteArray =
    pdfBytes(HistoryPdf(page, PdfType.of(context)) { at, of -> context.getString(R.string.share_pdf_foot, at, of) })

private const val PDF = "application/pdf"
private const val CSV = "text/csv"
