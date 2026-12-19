package app.otto.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.garage.DriveHistory
import app.otto.model.Units
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import java.io.File
import kotlin.test.Test
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w360dp-h900dp-xhdpi")
class DriveHistoryShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun palette(dark: Boolean) = if (dark) OttoColors.Dark else OttoColors.Light

    private fun look(dark: Boolean) = if (dark) "dark" else "light"

    private fun show(history: DriveHistory, dark: Boolean) = compose.setContent {
        OttoTheme(dark) {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                DriveHistoryScreen(
                    history,
                    Units.Metric,
                    onPickDay = {},
                    onPickReading = {},
                    onBack = {},
                    modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
                    today = LocalDate(2026, 12, 19),
                )
            }
        }
    }

    private fun day(dark: Boolean) {
        show(shownDrives, dark)
        compose.activity.screen("drive-history-${look(dark)}").apply {
            assertCorner(palette(dark).page)
            assertShows(palette(dark).card)
            assertShows(palette(dark).warning)
            assertShows(palette(dark).fault)
        }
    }

    private fun calendar(dark: Boolean) {
        show(shownDrives, dark)
        compose.onNodeWithText("Thursday 17 December").performClick()
        compose.waitForIdle()
        dialogShot("drive-history-calendar-${look(dark)}").apply {
            assertShows(palette(dark).card)
            assertShows(palette(dark).line)
        }
    }

    private fun empty(dark: Boolean) {
        show(DriveHistory.NoDrives, dark)
        compose.activity.screen("drive-history-empty-${look(dark)}").apply {
            assertCorner(palette(dark).page)
            assertShows(palette(dark).card)
        }
    }

    private fun dialogShot(name: String): Bitmap {
        val view = ShadowDialog.getLatestDialog().window!!.decorView
        val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(image))
        File(File("build/screens").apply { mkdirs() }, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return image
    }

    @Test fun dayInLight() { day(dark = false) }

    @Test fun dayInDark() { day(dark = true) }

    @Test fun calendarInLight() { calendar(dark = false) }

    @Test fun calendarInDark() { calendar(dark = true) }

    @Test fun emptyInLight() { empty(dark = false) }

    @Test fun emptyInDark() { empty(dark = true) }
}
