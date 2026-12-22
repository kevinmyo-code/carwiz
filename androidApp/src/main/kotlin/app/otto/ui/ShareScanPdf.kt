package app.otto.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.otto.R

@Composable
fun rememberScanPdfSharer(carName: String): suspend (PrintedScan) -> PdfOutcome {
    val context = LocalContext.current
    return remember(context, carName) { { page -> shareScanPdf(context, carName, page) } }
}

private suspend fun shareScanPdf(context: Context, carName: String, page: PrintedScan): PdfOutcome {
    val names = PdfNames(
        file = context.getString(R.string.share_scan_pdf_name, carName),
        subject = context.getString(R.string.share_scan_pdf_subject, carName),
        chooser = context.getString(R.string.share_scan),
    )
    return sharePdf(context, names) { ScanPdf(page, PdfType.of(context)) { at, of -> context.getString(R.string.share_pdf_foot, at, of) } }
}
