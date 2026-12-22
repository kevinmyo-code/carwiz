package app.otto.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.garage.ScanShare
import app.otto.garage.sharedScan
import app.otto.model.Units
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class ScanPdfTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun printed(): PrintedScan {
        var page: PrintedScan? = null
        compose.setContent { page = printedScan(scanToShare, checkNotNull(scanToShare.sharedScan(ScanShare(vin = true, guesses = true))), Units.UsCustomary) }
        compose.waitForIdle()
        return checkNotNull(page)
    }

    private fun pdf(page: PrintedScan) = ScanPdf(page, PdfType.of(compose.activity)) { at, of -> "Made with Otto · Page $at of $of" }

    private fun pageImage(pdf: ScanPdf, at: Int): Bitmap = Bitmap.createBitmap(LETTER_WIDTH * 2, LETTER_HEIGHT * 2, Bitmap.Config.ARGB_8888).also {
        pdf.draw(at, Canvas(it).apply { scale(2f, 2f) })
    }

    @Test
    fun anOrdinaryScanFitsOnOnePageAndIsSavedForReview() {
        val pdf = pdf(printed())
        assertEquals(1, pdf.count)
        val image = pageImage(pdf, 0)
        File("build/screens").mkdirs()
        File("build/screens/share-scan-pdf-page.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.assertCorner(OttoColors.Light.paper)
        image.assertShows(OttoColors.Light.onPaper)
    }

    @Test
    fun aScanWithManyCodesRunsOverMorePages() {
        val page = printed()
        val many = page.copy(sections = page.sections + PrintedSection("Codes", null, List(60) { PrintedScanRow.Code("P0301", "Cylinder 1 misfire detected", "Stored") }))
        val pdf = pdf(many)
        assertTrue(pdf.count > 2)
        repeat(pdf.count) { pageImage(pdf, it) }
    }

    private fun screen(dark: Boolean, all: Boolean) {
        compose.setContent {
            OttoTheme(dark) { ShareScanScreen(scanToShare, Units.UsCustomary, { PdfOutcome.Shared }, {}, Modifier.fillMaxSize().background(OttoTheme.colors.page)) }
        }
        if (all) listOf("VIN", "Otto's guess").forEach { compose.onNodeWithText(it).performClick() }
        compose.waitForIdle()
        compose.activity.screen("share-scan-${if (all) "all-" else ""}${if (dark) "dark" else "light"}").assertShows(OttoColors.Light.onPaper)
    }

    @Test @Config(qualifiers = "w360dp-h1700dp-xhdpi")
    fun screenInLight() = screen(dark = false, all = false)

    @Test @Config(qualifiers = "w360dp-h1700dp-xhdpi")
    fun screenInDark() = screen(dark = true, all = false)

    @Test @Config(qualifiers = "w360dp-h1900dp-xhdpi")
    fun screenWithEverythingInLight() = screen(dark = false, all = true)
}
