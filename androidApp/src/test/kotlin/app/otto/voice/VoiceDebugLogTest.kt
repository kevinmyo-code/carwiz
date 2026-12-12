package app.otto.voice

import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.test.Test
import kotlin.test.assertEquals

class VoiceDebugLogTest {
    @Test
    fun voiceLinesGoToTheDebugLogUnderOttoVoice() {
        val written = mutableListOf<Pair<String, String>>()
        voiceLog(DebugLog { topic, message -> written += topic.tag to message }).write("mic on")
        assertEquals(listOf("Otto/Voice" to "mic on"), written)
        assertEquals("Otto/Voice", LogTopic.Voice.tag)
    }
}
