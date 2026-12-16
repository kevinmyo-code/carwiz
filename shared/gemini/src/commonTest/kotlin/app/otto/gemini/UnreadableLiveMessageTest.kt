package app.otto.gemini

import app.otto.voice.AudioWindow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class UnreadableLiveMessageTest {
    private val sockets = FakeLiveSockets()
    private val logged = mutableListOf<String>()

    @Test
    fun aMessageThatIsNotJsonFailsTheTurnAndLogsItsKindAndSizeButNotItsText() = runTest {
        val speechToText = GeminiSpeechToText(sockets, backgroundScope, testScheduler.timeSource, logged::add)
        speechToText.send(window())
        socket().hear("setup-complete")
        socket().hear("final-first")
        socket().hearRaw(NOT_JSON)
        val failure = assertFailsWith<GeminiFailed> { speechToText.finishTurn {} }
        assertEquals("speech to text refused: unreadable_message", failure.message)
        assertTrue("stt_unreadable kind=not_json chars=${NOT_JSON.length}" in logged)
        assertTrue(logged.none { "P0420" in it })
        assertTrue(socket().closed)
    }

    @Test
    fun jsonThatIsNotAnObjectIsLoggedAsItsOwnKind() = runTest {
        val speechToText = GeminiSpeechToText(sockets, backgroundScope, testScheduler.timeSource, logged::add)
        speechToText.send(window())
        socket().hear("setup-complete")
        socket().hearRaw(NOT_OBJECT)
        assertFailsWith<GeminiFailed> { speechToText.finishTurn {} }
        assertTrue("stt_unreadable kind=not_object chars=${NOT_OBJECT.length}" in logged)
    }

    @Test
    fun readableMessagesStillGiveTheWordsAndLogNothingUnreadable() = runTest {
        val speechToText = GeminiSpeechToText(sockets, backgroundScope, testScheduler.timeSource, logged::add)
        speechToText.send(window())
        socket().hear("setup-complete")
        socket().hear("final-first")
        val words = async { speechToText.finishTurn {} }
        runCurrent()
        socket().hear("final-last")
        socket().hear("turn-complete")
        assertEquals("What does P0301 mean?", words.await())
        assertTrue(logged.none { it.startsWith("stt_unreadable") })
    }

    private fun socket() = sockets.opened.first()

    private fun window() = AudioWindow(ShortArray(AudioWindow.SAMPLES), TimeSource.Monotonic.markNow())

    private companion object {
        const val NOT_JSON = "{\"serverContent\": {\"inputTranscription\": {\"text\": \"is P0420 bad"
        const val NOT_OBJECT = "[\"is P0420 bad\"]"
    }
}
