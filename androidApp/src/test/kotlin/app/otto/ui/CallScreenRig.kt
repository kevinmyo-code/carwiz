package app.otto.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.junit4.v2.createComposeRule
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.MicAccess
import app.otto.voice.Photo
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp")
abstract class CallScreenRig {
    @get:Rule
    val compose = createComposeRule()

    protected val pickedUp = CallScreenState(CallState.Listening, listOf(TranscriptLine(Who.Otto, "Otto here!")), AudioMode.Speaker, length = { Duration.ZERO })
    protected val typed = mutableListOf<String>()
    protected val switched = mutableListOf<AudioMode>()
    protected val mutes = mutableListOf<Boolean>()
    protected val chats = mutableListOf<Boolean>()
    protected var hungUp = 0
    protected var openedSettings = 0
    protected val openedLinks = mutableListOf<String>()
    private val links = object : UriHandler {
        override fun openUri(uri: String) {
            openedLinks += uri
        }
    }

    protected fun show(
        state: CallScreenState,
        mic: MicAccess = MicAccess.Allowed,
        demoVoice: Boolean = false,
        notificationsOff: Boolean = false,
    ) = compose.setContent {
        CompositionLocalProvider(LocalUriHandler provides links) {
            OttoTheme {
                CallScreen(
                    state = state,
                    demoVoice = demoVoice,
                    onType = { typed += it },
                    onSwitch = { switched += it },
                    onHangUp = { hungUp++ },
                    onMute = { mutes += it },
                    onChat = { chats += it },
                    mic = mic,
                    notificationsOff = notificationsOff,
                    onOpenAppSettings = { openedSettings++ },
                    photoButton = { Text("Photo slot") },
                )
            }
        }
    }

    protected companion object {
        const val MIC_OFF = "Speaker needs the microphone"
        const val NOTIFICATIONS_OFF = "Notifications are off"
        const val PHOTO_SENT = "Photo sent to Otto"
    }
}
