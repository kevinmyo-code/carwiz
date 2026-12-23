package app.otto

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import app.otto.model.CarId
import app.otto.theme.OttoColors
import app.otto.ui.CallViewModel
import app.otto.ui.assertTopCorner
import app.otto.ui.screen
import app.otto.voice.AudioMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-mdpi")
class CallMotionInAppTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()
    private val colors = OttoColors.Light

    private fun pass(millis: Long) = compose.mainClock.advanceTimeBy(millis)

    @Test
    fun aCallGrowsOutOfHomeAndFoldsBackIntoItsCallBlock() {
        runBlocking { app.graph.garage.update { it.add(CarId("gti"), "GTI") } }
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { ViewModelProvider(activity)[CallViewModel::class.java].start(AudioMode.ChatOnly) }
        pass(200)
        fun shot(name: String) = activity.screen("app-call-$name")
        shot("grows").assertTopCorner(colors.page)
        assertEquals(colors.callPage, Color(shot("grows").getPixel(20, 600)))
        pass(500)
        shot("grown").assertTopCorner(colors.callPage)
        compose.onNodeWithText("Hang up").performClick()
        pass(150)
        assertEquals(colors.callPage, Color(shot("folds").getPixel(20, 600)))
        compose.onNodeWithText("Hang up").assertDoesNotExist()
        compose.onNodeWithText("Call Otto", substring = true).assertExists()
        pass(500)
        shot("folded").assertTopCorner(colors.page)
    }
}
