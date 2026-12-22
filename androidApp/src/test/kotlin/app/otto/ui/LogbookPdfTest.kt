package app.otto.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.Color
import app.otto.storage.sharedFileUri
import app.otto.theme.OttoColors
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LogbookPdfTest {
    private val context = RuntimeEnvironment.getApplication()
    private val heads = PrintedHeads("Date", "Mileage", "Description", "Cost")
    private val feet = mutableListOf<Pair<Int, Int>>()

    private fun row(at: Int) = PrintedRow("Mar ${at % 28 + 1}", "${90_000 - at * 100}", null, "Oil change $at", "$62", "Done by Midas · Synthetic 5W-30".takeIf { at % 4 == 0 })

    private fun printed(lines: List<PrintedLine>) = PrintedLogbook("Service logbook", "2018 Toyota Corolla", "VIN not shown", "93,342 mi · 120 entries · Shared Dec 19, 2026", heads, lines)

    private fun pdf(lines: List<PrintedLine>) = LogbookPdf(printed(lines), PdfType.of(context)) { at, of -> "Made with Otto · Page $at of $of".also { feet += at to of } }

    private fun pageImage(pdf: LogbookPdf, at: Int): Bitmap {
        val image = Bitmap.createBitmap(LETTER_WIDTH * 2, LETTER_HEIGHT * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        canvas.scale(2f, 2f)
        pdf.draw(at, canvas)
        return image
    }

    private val manyLines: List<PrintedLine> = listOf(PrintedLine.Year("2026")) + (0 until 60).map { PrintedLine.Row(row(it)) } +
        PrintedLine.Year("2025") + (60 until 120).map { PrintedLine.Row(row(it)) }

    @Test
    fun manyRowsSpreadOverNumberedLetterPagesWithEveryLineOnce() {
        val pdf = pdf(manyLines)
        assertEquals(6, pdf.pages.size)
        assertEquals(manyLines, pdf.pages.flatten())
        pdf.pages.indices.forEach { pageImage(pdf, it) }
        assertEquals((1..6).map { it to 6 }, feet)
    }

    @Test
    fun aYearHeadNeverEndsAPage() {
        pdf(manyLines).pages.forEach { page -> assertEquals(false, page.last() is PrintedLine.Year) }
    }

    @Test
    fun aShortLogbookIsOnePage() {
        assertEquals(1, pdf((0 until 3).map { PrintedLine.Row(row(it)) }).pages.size)
    }

    @Test
    fun theFirstPageIsDrawnOnPaperAndSavedForReview() {
        val pdf = pdf(listOf(PrintedLine.Year("2026")) + (0 until 30).map { PrintedLine.Row(row(it)) })
        val image = pageImage(pdf, 0)
        File("build/screens").mkdirs()
        File("build/screens/share-logbook-pdf-page.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.assertCorner(OttoColors.Light.paper)
        image.assertShows(OttoColors.Light.onPaper)
        image.assertShowsNot(Color.Black)
    }

    @Test
    fun theFileIsNamedForTheCarAndServedToOtherApps() {
        val file = pdfFile(context, "Mum's: Corolla/2 logbook.pdf")
        assertEquals("Mum's- Corolla-2 logbook.pdf", file.name)
        assertEquals("content", sharedFileUri(context, file).scheme)
    }
}
