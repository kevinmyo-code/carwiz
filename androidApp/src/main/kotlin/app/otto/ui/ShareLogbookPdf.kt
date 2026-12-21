package app.otto.ui

import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfDocument
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.otto.R
import app.otto.storage.sharedFileUri
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PdfOutcome { Shared, Failed }

private val notInFileNames = Regex("""[\\/:*?"<>|\p{Cntrl}]""")

fun sharedLogbooks(context: Context) = File(context.cacheDir, "logbooks")

fun logbookPdfFile(context: Context, carName: String): File =
    File(sharedLogbooks(context), context.getString(R.string.share_pdf_name, carName).replace(notInFileNames, "-"))

fun writeLogbookPdf(pdf: LogbookPdf, file: File) {
    file.parentFile?.mkdirs()
    val document = PdfDocument()
    try {
        pdf.pages.indices.forEach { at ->
            val page = document.startPage(PdfDocument.PageInfo.Builder(LETTER_WIDTH, LETTER_HEIGHT, at + 1).create())
            pdf.draw(at, page.canvas)
            document.finishPage(page)
        }
        file.outputStream().use(document::writeTo)
    } finally {
        document.close()
    }
}

@Composable
fun rememberLogbookPdfSharer(carName: String): suspend (PrintedLogbook) -> PdfOutcome {
    val context = LocalContext.current
    return remember(context, carName) { { page -> shareLogbookPdf(context, carName, page) } }
}

private suspend fun shareLogbookPdf(context: Context, carName: String, page: PrintedLogbook): PdfOutcome {
    val file = logbookPdfFile(context, carName)
    try {
        withContext(Dispatchers.IO) {
            val pdf = LogbookPdf(page, PdfType.of(context)) { at, of -> context.getString(R.string.share_pdf_foot, at, of) }
            writeLogbookPdf(pdf, file)
        }
    } catch (_: IOException) {
        return PdfOutcome.Failed
    }
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/pdf")
        .putExtra(Intent.EXTRA_STREAM, sharedFileUri(context, file))
        .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_pdf_subject, carName))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, context.getString(R.string.share_logbook)))
    return PdfOutcome.Shared
}
