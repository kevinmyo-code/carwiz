package app.otto.background

import app.otto.obd.DebugLog
import app.otto.voice.AudioMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ForegroundRefusalTest {
    private val lines = mutableListOf<String>()
    private val refusal = ForegroundRefusal(DebugLog { topic, message -> lines += "${topic.tag} $message" })
    private val aCall = BackgroundWork(AudioMode.Speaker, watching = null)
    private var tries = 0

    private fun refusedFor(times: Int): () -> Unit = {
        tries++
        if (tries <= times) throw IllegalStateException("startForegroundService() not allowed")
    }

    @Test
    fun aStartRefusedOnceIsRetriedAndRaisesNoNotice() {
        assertTrue(refusal.tryTwice(aCall, "background service", refusedFor(1)))
        assertEquals(2, tries)
        assertFalse(refusal.raised.value)
    }

    @Test
    fun aStartRefusedTwiceRaisesTheNoticeAndLogsEachRefusal() {
        assertFalse(refusal.tryTwice(aCall, "background service", refusedFor(2)))
        assertEquals(2, tries)
        assertTrue(refusal.raised.value)
        assertEquals(2, lines.count { it.startsWith("Otto/Voice background service refused") }, lines.joinToString("\n"))
    }

    @Test
    fun aRefusedTypeCountsAsARefusal() {
        val refused = refusal.tryTwice(aCall, "background service") { throw SecurityException("needs RECORD_AUDIO") }
        assertFalse(refused)
        assertTrue(refusal.raised.value)
    }

    @Test
    fun aLaterStartThatWorksClearsTheNotice() {
        refusal.tryTwice(aCall, "background service", refusedFor(2))
        assertTrue(refusal.tryTwice(aCall, "background service") {})
        assertFalse(refusal.raised.value)
    }

    @Test
    fun workThatStopsClearsTheNotice() {
        refusal.tryTwice(aCall, "background service", refusedFor(2))
        refusal.clear()
        assertFalse(refusal.raised.value)
    }
}
