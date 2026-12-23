package app.otto.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.garage.SavedCar
import app.otto.theme.OttoColors
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rUS-w360dp-h1240dp-xhdpi")
class HealthHistoryShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun palette(dark: Boolean) = if (dark) OttoColors.Dark else OttoColors.Light

    private fun look(dark: Boolean) = if (dark) "dark" else "light"

    private fun shot(name: String, dark: Boolean, screen: @Composable () -> Unit): Bitmap {
        compose.setContent { OttoTheme(dark) { Box(Modifier.fillMaxSize().background(OttoTheme.colors.page)) { screen() } } }
        return compose.activity.screen("$name-${look(dark)}").apply {
            assertCorner(palette(dark).page)
            assertShows(palette(dark).warning)
            assertShows(palette(dark).line)
            assertShows(palette(dark).segmentOff)
        }
    }

    private fun opened(name: String, car: SavedCar, dark: Boolean) =
        shot(name, dark) { HealthHistoryScreen(car.name, null, car.timeline(), callLive = false, onCall = {}, onShare = {}, onBack = {}) }

    private fun block(car: SavedCar, dark: Boolean) =
        shot("health-history-block", dark) { HealthHistoryBlock(car.timeline(), null, onOpen = {}, Modifier.padding(OttoSpace.row)) }

    @Test fun repairedInLight() { opened("health-history", repairedCar, dark = false).assertShows(OttoColors.Light.fault) }

    @Test fun repairedInDark() { opened("health-history", repairedCar, dark = true).assertShows(OttoColors.Dark.fault) }

    @Test fun troubledInLight() { opened("health-history-on", troubledCar, dark = false) }

    @Test fun troubledInDark() { opened("health-history-on", troubledCar, dark = true) }

    @Test @Config(qualifiers = "w360dp-h480dp-xhdpi")
    fun blockInLight() { block(repairedCar, dark = false) }

    @Test @Config(qualifiers = "w360dp-h480dp-xhdpi")
    fun blockInDark() { block(troubledCar, dark = true) }

    @Test @Config(qualifiers = "w360dp-h2200dp-xhdpi", fontScale = 2f)
    fun repairedInLargeText() { opened("health-history-large", repairedCar, dark = false) }

    @Test @Config(qualifiers = "w360dp-h900dp-xhdpi", fontScale = 2f)
    fun blockInLargeText() { shot("health-history-block-large", dark = false) { HealthHistoryBlock(troubledCar.timeline(), null, onOpen = {}, Modifier.padding(OttoSpace.row)) } }
}
