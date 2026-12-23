package app.otto.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.cartools.CodeFactsShown
import app.otto.cartools.FrameLookup
import app.otto.cartools.frameFor
import app.otto.garage.DriveTrend
import app.otto.model.Units
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import app.otto.voice.CarCode
import app.otto.voice.PlaybookLookup
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w360dp-h2600dp-xhdpi")
class TroubleCodeShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val saved = car("Civic", reads(stored = codes("P0171")).saving(idlingLeanFrame)).frameFor(leanCode, Units.Metric)
    private val misfire = DtcCode.parse("P0301")!!

    private fun shot(name: String, dark: Boolean, facts: PlaybookLookup, lookup: FrameLookup, trend: DriveTrend? = null, code: DtcCode = leanCode): Bitmap {
        compose.setContent {
            OttoTheme(dark) {
                TroubleCodeScreen(code, null, setOf(CodeKind.Stored), CodeFactsShown.Shown(facts), lookup, trend, onDeeperLook = {}, onBack = {}, Modifier.fillMaxSize().background(OttoTheme.colors.page))
            }
        }
        return compose.activity.screen("$name-${if (dark) "dark" else "light"}")
    }

    private fun palette(dark: Boolean) = if (dark) OttoColors.Dark else OttoColors.Light

    private fun lean(dark: Boolean) = shot("trouble-code", dark, PlaybookLookup.Found(leanFacts), saved, leanTrend).apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).alert)
        assertShows(palette(dark).fault)
        assertShows(palette(dark).segmentOff)
    }

    private fun checkedMisfire(dark: Boolean) = shot("trouble-code-misfire", dark, checkedFacts(misfire, truck.details), FrameLookup.NoneForCode, code = misfire).assertCorner(palette(dark).page)

    private fun noNotes(dark: Boolean) = shot("trouble-code-no-notes", dark, PlaybookLookup.NoPlaybook(CarCode("P0171", "System Too Lean Bank 1")), FrameLookup.NoneForCode).apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).card)
        assertShowsNot(palette(dark).segmentOff)
    }

    @Test fun leanInLight() { lean(dark = false) }

    @Test fun leanInDark() { lean(dark = true) }

    @Test fun misfireInLight() = checkedMisfire(dark = false)

    @Test fun misfireInDark() = checkedMisfire(dark = true)

    @Test @Config(qualifiers = "en-rGB-w360dp-h780dp-xhdpi")
    fun noNotesInLight() { noNotes(dark = false) }

    @Test @Config(qualifiers = "en-rGB-w360dp-h780dp-xhdpi")
    fun noNotesInDark() { noNotes(dark = true) }
}
