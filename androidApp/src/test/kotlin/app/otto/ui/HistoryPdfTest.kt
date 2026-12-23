package app.otto.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.Color
import app.otto.storage.forgetSharedPaths
import app.otto.storage.sharedFileUri
import app.otto.theme.OttoColors
import java.io.File
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HistoryPdfTest {
    private val context = RuntimeEnvironment.getApplication()
    private val heads = PrintedHeads("Date", "Mileage", "Description", "Cost")
    private val health = PrintedSection(
        "Health, last 6 months",
        note = null,
        rows = listOf(
            PrintedFact.Line("No codes since Oct 2"),
            PrintedFact.Code("P0301", "Cylinder 1 Misfire Detected. Stored Jul 14 to Sep 20", "Fixed Sep 21"),
        ),
    )
    private val feet = mutableListOf<Pair<Int, Int>>()

    @BeforeTest
    fun readTheSharedPathsOfThisTest() = forgetSharedPaths()

    private fun row(at: Int) = PrintedRow("Mar ${at % 28 + 1}", "${90_000 - at * 100}", null, "Oil change $at", "$62", "Done by Midas · Synthetic 5W-30".takeIf { at % 4 == 0 })

    private fun printed(lines: List<PrintedLine>) = PrintedHistory(
        "Car history report",
        "2018 Toyota Corolla",
        listOf("VIN 2T1BURHE0JC000001, read from the car", "93,342 mi, read from the car Dec 19, 2026", "120 saved scans since Mar 2, 2026", "Shared Dec 19, 2026"),
        "The seller chose not to show: costs, shops, and notes.",
        listOf(health),
        PrintedTable("Maintenance and codes", "Otto did not check the entries that say Added by the owner. The codes came from the car.", heads, lines),
        "Sealed by Otto. To check that nobody changed this file, open https://otto.test/report and pick it.",
    )

    private fun pdf(lines: List<PrintedLine>) = HistoryPdf(printed(lines), PdfType.of(context)) { at, of -> "Made with Otto · Page $at of $of".also { feet += at to of } }

    private fun pageImage(pdf: HistoryPdf, at: Int): Bitmap {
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
        assertEquals(7, pdf.pages.size)
        assertEquals(manyLines, pdf.pages.flatten())
        pdf.pages.indices.forEach { pageImage(pdf, it) }
        assertEquals((1..7).map { it to 7 }, feet)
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
        val pdf = pdf(listOf(PrintedLine.Year("2026")) + (0 until 14).map { PrintedLine.Row(row(it)) })
        val image = pageImage(pdf, 0)
        File("build/screens").mkdirs()
        File("build/screens/share-history-pdf-page.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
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
