package app.otto.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.otto.voice.DirectStack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SavedDirectVoiceTest {
    private val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("settings-test", Context.MODE_PRIVATE)

    @Test
    fun aNewInstallUsesTheRelayAndWouldPickAllGemini() {
        val saved = SavedDirectVoice(prefs)
        assertNull(saved.stackIfOn())
        assertEquals(DirectStack.AllGemini, saved.stack.value)
    }

    @Test
    fun thePickedStackSurvivesARestartAndRunsOnlyWhileTheSwitchIsOn() {
        SavedDirectVoice(prefs).choose(DirectStack.GeminiWithCartesia)
        val restarted = SavedDirectVoice(prefs)
        assertNull(restarted.stackIfOn())
        restarted.choose(true)
        assertEquals(DirectStack.GeminiWithCartesia, SavedDirectVoice(prefs).stackIfOn())
    }

    @Test
    fun aBrainSavedBeforeAllGeminiExistedKeepsItsCartesiaStack() {
        prefs.edit().putString("direct_voice_brain", "bedrock").putBoolean("direct_voice", true).commit()
        assertEquals(DirectStack.GemmaWithCartesia, SavedDirectVoice(prefs).stackIfOn())
    }
}
