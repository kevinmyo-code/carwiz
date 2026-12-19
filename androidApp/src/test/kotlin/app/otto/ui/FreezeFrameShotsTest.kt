package app.otto.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.cartools.FrameLookup
import app.otto.cartools.frameFor
import app.otto.model.Units
import app.otto.obd.CodeKind
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1300dp-xhdpi")
class FreezeFrameShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val saved = car("Civic", reads(stored = codes("P0171")).saving(idlingLeanFrame)).frameFor(leanCode, Units.Metric)

    private fun shot(name: String, dark: Boolean, lookup: FrameLookup): Bitmap {
        compose.setContent {
            OttoTheme(dark) {
                FreezeFrameScreen(leanCode, setOf(CodeKind.Stored), lookup, onBack = {}, Modifier.fillMaxSize().background(OttoTheme.colors.page))
            }
        }
        return compose.activity.screen(name)
    }

    private fun palette(dark: Boolean) = if (dark) OttoColors.Dark else OttoColors.Light

    private fun look(dark: Boolean) = if (dark) "dark" else "light"

    private fun frame(dark: Boolean) = shot("freeze-frame-${look(dark)}", dark, saved).apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).alert)
        assertShows(palette(dark).fault)
        assertShows(palette(dark).segmentOff)
    }

    private fun noFrame(dark: Boolean) = shot("freeze-frame-none-${look(dark)}", dark, FrameLookup.NoneForCode).apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).card)
        assertShowsNot(palette(dark).segmentOff)
    }

    @Test fun frameInLight() { frame(dark = false) }

    @Test fun frameInDark() { frame(dark = true) }

    @Test @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun noFrameInLight() { noFrame(dark = false) }

    @Test @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun noFrameInDark() { noFrame(dark = true) }
}
