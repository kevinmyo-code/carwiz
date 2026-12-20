package app.otto.debug

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import app.otto.BuildConfig
import app.otto.OttoApplication
import app.otto.obd.LogTopic
import app.otto.voice.AudioMode
import app.otto.voice.TranscriptLine
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
class InjectedTurnReceiverTest {
    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()

    @AfterTest
    fun hangUp() {
        app.graph.currentCall.close()
        idle()
    }

    @Test
    fun textSentDuringACallBecomesAUserTurnMarkedInjected() {
        startCall()
        receive(Intent().putExtra(InjectedTurnReceiver.TEXT, " $QUESTION "))
        assertEquals(listOf(QUESTION), userLines())
        assertTrue(voiceLines().any { it.startsWith("turn_start") && it.contains("via=injected") }, "voice log ${voiceLines()}")
    }

    @Test
    fun textSentWithNoCallIsLoggedAndIgnored() {
        receive(Intent().putExtra(InjectedTurnReceiver.TEXT, QUESTION))
        assertNull(app.graph.currentCall.call.value)
        assertEquals(listOf("debug_say ignored reason=no_call"), voiceLines().filter { it.startsWith("debug_say") })
    }

    @Test
    fun blankOrMissingTextIsLoggedAndIgnoredDuringACall() {
        startCall()
        receive(Intent().putExtra(InjectedTurnReceiver.TEXT, "   "))
        receive(Intent())
        assertEquals(emptyList(), userLines())
        assertEquals(List(2) { "debug_say ignored reason=no_text" }, voiceLines().filter { it.startsWith("debug_say") })
        assertTrue(voiceLines().none { it.contains("via=injected") }, "voice log ${voiceLines()}")
    }

    @Test
    fun onlyTheShellCanSendTheBroadcastBecauseTheReceiverNeedsDump() {
        val receiver = ComponentName(app, InjectedTurnReceiver::class.java)
        val info = app.packageManager.getReceiverInfo(receiver, 0)
        assertEquals(Manifest.permission.DUMP, info.permission)
        val action = Intent("${BuildConfig.APPLICATION_ID}.DEBUG_SAY").setPackage(app.packageName)
        assertEquals(listOf(receiver.className), app.packageManager.queryBroadcastReceivers(action, 0).map { it.activityInfo.name })
    }

    private fun startCall() {
        app.graph.currentCall.start(AudioMode.ChatOnly)
        idle()
    }

    private fun receive(intent: Intent) {
        InjectedTurnReceiver().onReceive(app, intent)
        idle()
    }

    private fun userLines() = checkNotNull(app.graph.currentCall.call.value).transcript.value.filter { it.who == TranscriptLine.Who.User }.map { it.text }

    private fun voiceLines() = ShadowLog.getLogsForTag(LogTopic.Voice.tag).map { it.msg }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private companion object {
        const val QUESTION = "what's wrong with my car"
    }
}
