package app.otto.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.garage.ClearEnd
import app.otto.garage.CodeClear
import app.otto.garage.CodesStep
import app.otto.garage.SavedCar
import app.otto.obd.DtcCode
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.time.Clock
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class CodesShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val stored = listOf(DtcCode.parse("P0171")!!, DtcCode.parse("P0420")!!)
    private val troubled = reads(stored = codes("P0171", "P0420"), pending = codes("P0300"), engineLight = true)
    private val gti = car("GTI", troubled)
    private val clearedGti = car("GTI", troubled, reads())

    private fun show(dark: Boolean, step: CodesStep, car: SavedCar = gti) {
        compose.setContent {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                OttoTheme(dark) {
                    CodesScreen(car, picked = true, step, CodesActions({}, {}, {}, {}), onOpenCode = {}, onShare = {}, onAdapter = {}, onBack = {}, Modifier.fillMaxSize().background(OttoTheme.colors.page))
                }
            }
        }
    }

    private fun palette(dark: Boolean) = if (dark) OttoColors.Dark else OttoColors.Light

    private fun look(dark: Boolean) = if (dark) "dark" else "light"

    private fun idle(dark: Boolean): Bitmap {
        show(dark, CodesStep.Idle)
        return compose.activity.screen("codes-${look(dark)}").apply {
            assertShows(palette(dark).alert)
            assertShows(palette(dark).ink)
        }
    }

    private fun asking(dark: Boolean): Bitmap {
        show(dark, CodesStep.Asking(stored))
        compose.waitForIdle()
        return compose.activity.screenWithSheet("codes-ask-${look(dark)}").apply { assertShows(palette(dark).card) }
    }

    private fun cleared(dark: Boolean): Bitmap {
        show(dark, CodesStep.Ended(CodeClear(Clock.System.now(), stored, ClearEnd.Cleared, null)), clearedGti)
        return compose.activity.screen("codes-cleared-${look(dark)}").apply { assertCorner(palette(dark).page) }
    }

    private fun scanning(dark: Boolean): Bitmap {
        show(dark, CodesStep.Scanning)
        return compose.activity.screen("codes-scanning-${look(dark)}").apply { assertShows(palette(dark).scan) }
    }

    @Test fun scanningInLight() { scanning(dark = false) }

    @Test fun scanningInDark() { scanning(dark = true) }

    @Test fun idleInLight() { idle(dark = false) }

    @Test fun idleInDark() { idle(dark = true) }

    @Test fun askingInLight() { asking(dark = false) }

    @Test fun askingInDark() { asking(dark = true) }

    @Test fun clearedInLight() { cleared(dark = false) }

    @Test fun clearedInDark() { cleared(dark = true) }
}
