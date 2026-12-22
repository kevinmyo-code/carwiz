package app.otto.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.otto.R

@Composable
fun rememberLogbookPdfSharer(carName: String): suspend (PrintedLogbook) -> PdfOutcome {
    val context = LocalContext.current
    return remember(context, carName) { { page -> shareLogbookPdf(context, carName, page) } }
}

private suspend fun shareLogbookPdf(context: Context, carName: String, page: PrintedLogbook): PdfOutcome {
    val names = PdfNames(
        file = context.getString(R.string.share_pdf_name, carName),
        subject = context.getString(R.string.share_pdf_subject, carName),
        chooser = context.getString(R.string.share_logbook),
    )
    return sharePdf(context, names) { LogbookPdf(page, PdfType.of(context)) { at, of -> context.getString(R.string.share_pdf_foot, at, of) } }
}
