package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class CallTitleTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(carName: String?, mode: AudioMode = AudioMode.Speaker, time: String = "1:24", textScale: Float = 1f) = compose.setContent {
        DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(textScale)) {
            OttoTheme {
                CompositionLocalProvider(LocalReducedMotion provides true) {
                    CallScreen(
                        state = CallScreenState(CallState.Speaking, listOf(TranscriptLine(Who.Otto, "Otto here.")), mode, length = { 84.seconds }),
                        onType = {},
                        onSwitch = {},
                        onHangUp = {},
                        carName = carName,
                        callTime = { time },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    private fun wordsShown(text: String): String {
        val laidOut = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(laidOut)) }
        return laidOut.single().run { text.take(getLineEnd(lineCount - 1, visibleEnd = true)) }
    }

    private fun assertTimeIsWhole(time: String) {
        assertEquals(time, wordsShown(time))
        assertTrue(compose.onNodeWithText(time).getUnclippedBoundsInRoot().right <= compose.onRoot().getUnclippedBoundsInRoot().right)
    }

    @Test
    fun aVoiceCallSaysOttoIsAnAiMechanicBesideTheCar() {
        show("1998 Jeep Cherokee")
        compose.onNodeWithText("AI mechanic · 1998 Jeep Cherokee").assertIsDisplayed()
    }

    @Test
    fun aChatSaysItToo() {
        show("1998 Jeep Cherokee", AudioMode.ChatOnly)
        compose.onNodeWithText("AI mechanic · 1998 Jeep Cherokee").assertIsDisplayed()
    }

    @Test
    fun aCallWithNoCarStillSaysIt() {
        show(carName = null)
        compose.onNodeWithText("AI mechanic").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun aLongCarNameCutsNeitherTheLabelNorTheTime() {
        show(LONG_NAME, time = "62:24", textScale = 2f)
        compose.activity.screen("call-title-long-name-large-text")
        assertTrue(wordsShown("AI mechanic · $LONG_NAME").startsWith("AI mechanic"))
        assertTimeIsWhole("62:24")
    }

    private companion object {
        const val LONG_NAME = "Grandpa's old 1998 Jeep Cherokee Sport with the lift kit and the loud exhaust"
    }
}
