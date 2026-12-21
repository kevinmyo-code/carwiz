package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ClipsAheadTest {
    private val log = mutableListOf<String>()
    private val decoded = CallClips(ClipPicker(FakeClipLibrary(), Random(1))) { ShortArray(0) }
    private var loads = 0
    private var unreadable = false

    private fun TestScope.clips() = ClipsAhead(CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler)), VoiceLog { log += it }) {
        loads++
        check(!unreadable) { "ring.m4a decoded to no audio" }
        decoded
    }

    @Test
    fun aCallThatStartsBeforeTheDecodeEndsWaitsForItWithoutDecodingAgain() = runTest {
        val clips = clips()
        clips.decodeAhead()
        val waiting = async { clips.ready() }
        runCurrent()
        assertSame(decoded, waiting.await())
        assertSame(decoded, clips.decoded())
        assertEquals(1, loads)
    }

    @Test
    fun clipsThatWereNeverDecodedAheadAreDecodedForTheFirstCall() = runTest {
        val clips = clips()
        assertSame(decoded, clips.ready())
        assertEquals(1, loads)
    }

    @Test
    fun anUnreadableDecodeIsLoggedAndTheNextCallTriesAgain() = runTest {
        val clips = clips()
        unreadable = true
        clips.decodeAhead()
        runCurrent()
        assertTrue(log.single().startsWith("FIXED CLIPS UNREADABLE: ring.m4a decoded to no audio"), "$log")
        unreadable = false
        assertSame(decoded, clips.ready())
        assertEquals(2, loads)
    }

    @Test
    fun aCallFailsLoudlyWhileTheClipsStayUnreadable() = runTest {
        val clips = clips()
        unreadable = true
        assertFailsWith<IllegalStateException> { clips.ready() }
    }
}
