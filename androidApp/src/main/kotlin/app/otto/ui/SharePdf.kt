package app.otto.ui

import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfDocument
import app.otto.storage.sharedFileUri
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PdfOutcome { Shared, Failed }

private val notInFileNames = Regex("""[\\/:*?"<>|\p{Cntrl}]""")

fun sharedPdfs(context: Context) = File(context.cacheDir, "logbooks")

fun asFileName(name: String): String = name.replace(notInFileNames, "-")

fun pdfFile(context: Context, name: String): File = File(sharedPdfs(context), asFileName(name))

fun writePdf(pdf: PdfPages, file: File) {
    file.parentFile?.mkdirs()
    val document = PdfDocument()
    try {
        repeat(pdf.count) { at ->
            val page = document.startPage(PdfDocument.PageInfo.Builder(LETTER_WIDTH, LETTER_HEIGHT, at + 1).create())
            pdf.draw(at, page.canvas)
            document.finishPage(page)
        }
        file.outputStream().use(document::writeTo)
    } finally {
        document.close()
    }
}

class PdfNames(val file: String, val subject: String, val chooser: String)

suspend fun sharePdf(context: Context, names: PdfNames, make: () -> PdfPages): PdfOutcome {
    val file = pdfFile(context, names.file)
    try {
        withContext(Dispatchers.IO) { writePdf(make(), file) }
    } catch (_: IOException) {
        return PdfOutcome.Failed
    }
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/pdf")
        .putExtra(Intent.EXTRA_STREAM, sharedFileUri(context, file))
        .putExtra(Intent.EXTRA_SUBJECT, names.subject)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, names.chooser))
    return PdfOutcome.Shared
}
