package app.otto.background

import app.otto.voice.AudioMode
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class LinkGateTest {
    private val gate = LinkGate()

    private suspend fun open() = gate.open.first()

    @Test
    fun theLinkStaysShutWithNoAppOnScreenAndNoForegroundService() = runTest {
        assertFalse(open())
    }

    @Test
    fun theAppOnScreenOpensTheLink() = runTest {
        gate.appShown(true)
        assertTrue(open())
        gate.appShown(false)
        assertFalse(open())
    }

    @Test
    fun aForegroundServiceThatShowsTheWatchKeepsTheLinkOpenInTheBackground() = runTest {
        gate.serviceShows(BackgroundWork(AudioMode.Speaker, watching = Watching("GTI", "OBDLink CX", connected = true)))
        assertTrue(open())
    }

    @Test
    fun aForegroundServiceForACallOnlyDoesNotOpenTheLink() = runTest {
        gate.serviceShows(BackgroundWork(AudioMode.Speaker, watching = null))
        assertFalse(open())
    }

    @Test
    fun aStoppedServiceShutsTheLink() = runTest {
        gate.serviceShows(BackgroundWork(call = null, watching = Watching("GTI", "OBDLink CX", connected = true)))
        gate.serviceShows(null)
        assertFalse(open())
    }
}
