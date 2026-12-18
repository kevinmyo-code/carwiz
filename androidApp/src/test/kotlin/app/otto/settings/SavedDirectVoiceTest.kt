package app.otto.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.otto.voice.DirectBrain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SavedDirectVoiceTest {
    private val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("settings-test", Context.MODE_PRIVATE)

    @Test
    fun aNewInstallUsesTheRelayAndWouldPickGeminiOnVertex() {
        val saved = SavedDirectVoice(prefs)
        assertNull(saved.brainIfOn())
        assertEquals(DirectBrain.GeminiOnVertex, saved.brain.value)
    }

    @Test
    fun thePickedBrainSurvivesARestartAndRunsOnlyWhileTheSwitchIsOn() {
        SavedDirectVoice(prefs).choose(DirectBrain.GemmaOnBedrock)
        val restarted = SavedDirectVoice(prefs)
        assertNull(restarted.brainIfOn())
        restarted.choose(true)
        assertEquals(DirectBrain.GemmaOnBedrock, SavedDirectVoice(prefs).brainIfOn())
    }
}
