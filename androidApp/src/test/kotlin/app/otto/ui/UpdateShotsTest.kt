package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.graph.UpdateNeed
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
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class UpdateShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(dark: Boolean, need: UpdateNeed) = compose.setContent {
        OttoTheme(dark) {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                UpdateGate(need, onUpdate = {}, onNotNow = {}) { Box(Modifier.fillMaxSize().background(OttoTheme.colors.page)) }
            }
        }
    }

    @Test
    fun aRequiredUpdateInLight() {
        show(dark = false, UpdateNeed.Required)
        compose.activity.screen("update-required-light").assertCorner(OttoColors.Light.page)
    }

    @Test
    fun aRequiredUpdateInDark() {
        show(dark = true, UpdateNeed.Required)
        compose.activity.screen("update-required-dark").assertCorner(OttoColors.Dark.page)
    }

    @Test
    fun aRecommendedUpdateInLight() {
        show(dark = false, UpdateNeed.Recommended)
        compose.activity.screenWithSheet("update-recommended-light").assertShows(OttoColors.Light.card)
    }
}
