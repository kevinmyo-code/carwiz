package app.otto.gemini

import app.otto.voice.AudioWindow
import app.otto.voice.NoWordsHeard
import app.otto.voice.SpeechToTextFeed
import app.otto.voice.TurnMark
import app.otto.voice.TurnTimer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PausedBeforeSetUpTest {
    private val sockets = FakeLiveSockets()
    private val marks = mutableListOf<TurnMark>()

    @Test
    fun aSecondPartWhoseAudioWentOutWithTheFirstLogsNoWordsNotAVendorFailure() = runTest {
        val feed = SpeechToTextFeed(GeminiSpeechToText(sockets, backgroundScope, testScheduler.timeSource) {}, TurnTimer(testScheduler.timeSource) { marks += it })
        feed.userStarted(preRollWindows = 0)
        feed.heard(window())
        feed.userFinished()
        val first = async { feed.finalText(overOtto = false) { true } }
        runCurrent()
        feed.userStarted(preRollWindows = 0)
        feed.heard(window())
        feed.userFinished()
        val second = async { runCatching { feed.finalText(overOtto = false) { true } } }
        runCurrent()
        sockets.opened.first().hear("setup-complete")
        runCurrent()
        sockets.opened.first().hear("final-and-complete")
        assertEquals("Is it safe to drive?", first.await())
        assertIs<NoWordsHeard>(second.await().exceptionOrNull())
        assertEquals(emptyList(), marks.filterIsInstance<TurnMark.VendorFailed>())
        assertTrue(marks.any { it is TurnMark.HeardNoWords }, marks.toString())
    }

    private fun window() = AudioWindow(ShortArray(AudioWindow.SAMPLES) { 7 }, TimeSource.Monotonic.markNow())
}
