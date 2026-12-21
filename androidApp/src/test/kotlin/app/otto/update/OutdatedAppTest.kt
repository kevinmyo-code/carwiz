package app.otto.update

import android.os.Looper
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import app.otto.MainActivity
import app.otto.OutdatedOttoApplication
import app.otto.backend.WantedBuilds
import app.otto.voice.AudioMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = OutdatedOttoApplication::class, qualifiers = "w360dp-h780dp")
class OutdatedAppTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OutdatedOttoApplication>()

    private fun launch(): ActivityController<MainActivity> = Robolectric.buildActivity(MainActivity::class.java).setup().also { settle() }

    private fun settle() {
        compose.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
        compose.waitForIdle()
    }

    @Test
    fun aBuildBelowTheMinimumShowsOnlyTheUpdateScreenAndUpdateOpensPlay() {
        launch()
        compose.onNodeWithText(MUST_UPDATE).assertExists()
        compose.onNodeWithText(FIRST_RUN).assertDoesNotExist()
        compose.onNodeWithText(UPDATE).performClick()
        settle()
        assertTrue(app.play.isImmediateFlowVisible)
    }

    @Test
    fun aPhoneThatPlayHasNoUpdateForIsNotBlocked() {
        app.play.setUpdateNotAvailable()
        launch()
        compose.onNodeWithText(MUST_UPDATE).assertDoesNotExist()
        compose.onNodeWithText(FIRST_RUN).assertExists()
    }

    @Test
    fun updateOpensThePlayListingWhenPlayCannotUpdateInTheApp() {
        val activity = launch()
        app.play.setUpdateNotAvailable()
        compose.onNodeWithText(UPDATE).performClick()
        settle()
        assertEquals("market://details?id=${app.packageName}", shadowOf(activity.get()).nextStartedActivity.dataString)
    }

    @Test
    fun aLiveCallIsNotInterruptedAndTheUpdateComesAfterIt() {
        launch()
        compose.runOnUiThread { app.graph.currentCall.start(AudioMode.ChatOnly) }
        settle()
        compose.onNodeWithText(MUST_UPDATE).assertDoesNotExist()
        compose.runOnUiThread { app.graph.currentCall.close() }
        settle()
        compose.onNodeWithText(MUST_UPDATE).assertExists()
    }

    @Test
    fun aRecommendedUpdateKeepsTheAppAndNotNowClosesIt() {
        app.wanted = WantedBuilds(minimum = null, recommended = OutdatedOttoApplication.NEWER_BUILD, storeUrl = null)
        launch()
        compose.onNodeWithText(COULD_UPDATE).assertExists()
        compose.onNodeWithText(FIRST_RUN).assertExists()
        compose.onNodeWithText("Not now").performClick()
        settle()
        compose.onNodeWithText(COULD_UPDATE).assertDoesNotExist()
    }

    private companion object {
        const val MUST_UPDATE = "Update Otto to keep going"
        const val COULD_UPDATE = "A new version of Otto is ready"
        const val UPDATE = "Update"
        const val FIRST_RUN = "Set up your first car"
    }
}
