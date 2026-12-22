package app.otto.ui

import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfDocument
import app.otto.storage.sharedFileUri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PdfOutcome { Shared, SharedWithoutSeal, Failed }

private val notInFileNames = Regex("""[\\/:*?"<>|\p{Cntrl}]""")

fun sharedPdfs(context: Context) = File(context.cacheDir, "logbooks")

fun asFileName(name: String): String = name.replace(notInFileNames, "-")

fun pdfFile(context: Context, name: String): File = File(sharedPdfs(context), asFileName(name))

fun pdfBytes(pdf: PdfPages): ByteArray {
    val document = PdfDocument()
    try {
        repeat(pdf.count) { at ->
            val page = document.startPage(PdfDocument.PageInfo.Builder(LETTER_WIDTH, LETTER_HEIGHT, at + 1).create())
            pdf.draw(at, page.canvas)
            document.finishPage(page)
        }
        return ByteArrayOutputStream().also(document::writeTo).toByteArray()
    } finally {
        document.close()
    }
}

class PdfNames(val file: String, val subject: String, val chooser: String)

suspend fun sharePdf(context: Context, names: PdfNames, make: () -> PdfPages): PdfOutcome = shareFile(context, names, "application/pdf") { pdfBytes(make()) }

suspend fun shareFile(context: Context, names: PdfNames, type: String, bytes: suspend () -> ByteArray): PdfOutcome {
    val file = pdfFile(context, names.file)
    try {
        withContext(Dispatchers.IO) {
            file.parentFile?.mkdirs()
            file.writeBytes(bytes())
        }
    } catch (_: IOException) {
        return PdfOutcome.Failed
    }
    val send = Intent(Intent.ACTION_SEND)
        .setType(type)
        .putExtra(Intent.EXTRA_STREAM, sharedFileUri(context, file))
        .putExtra(Intent.EXTRA_SUBJECT, names.subject)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, names.chooser))
    return PdfOutcome.Shared
}
