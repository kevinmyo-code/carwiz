package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ClipsAheadTest {
    private val log = mutableListOf<String>()
    private val voice = MutableStateFlow(OttoVoice.Standard)
    private val loads = mutableListOf<OttoVoice>()
    private val decoded = mutableListOf<OttoVoice>()
    private var unreadable = false

    private fun fillerIn(voice: OttoVoice) = Clip("${voice.key}_filler", "One sec.")

    private fun audioIn(voice: OttoVoice) = shortArrayOf(voice.ordinal.toShort(), 7)

    private fun TestScope.clips() = ClipsAhead(CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler)), VoiceLog { log += it }, voice, Random(1)) { voice ->
        loads += voice
        check(!unreadable) { "ring.m4a decoded to no audio" }
        FixedClips(mapOf(ClipKind.Filler to listOf(fillerIn(voice))), mapOf(fillerIn(voice).id to lazy { audioIn(voice).also { decoded += voice } }))
    }

    private fun CallClips.filler() = picker.next(ClipKind.Filler)

    @Test
    fun aCallThatStartsBeforeTheDecodeEndsWaitsForItWithoutDecodingAgain() = runTest {
        val clips = clips()
        clips.decodeAhead()
        val waiting = async { clips.ready() }
        runCurrent()
        assertEquals(fillerIn(OttoVoice.Standard), waiting.await().filler())
        assertEquals(fillerIn(OttoVoice.Standard), clips.decoded().filler())
        assertEquals(listOf(OttoVoice.Standard), loads)
    }

    @Test
    fun aCallIsReadyBeforeAnySoundIsDecodedAndTheRestDecodesInTheBackground() = runTest {
        val clips = clips()
        val decodedWhenReady = async(UnconfinedTestDispatcher(testScheduler)) {
            clips.ready()
            decoded.toList()
        }
        assertEquals(emptyList(), decodedWhenReady.await())
        runCurrent()
        assertEquals(listOf(OttoVoice.Standard), decoded)
    }

    @Test
    fun clipsThatWereNeverDecodedAheadAreDecodedForTheFirstCall() = runTest {
        assertEquals(fillerIn(OttoVoice.Standard), clips().ready().filler())
        assertEquals(listOf(OttoVoice.Standard), loads)
    }

    @Test
    fun aCallBuiltBeforeAnythingIsDecodedFailsLoudly() = runTest {
        assertFailsWith<IllegalStateException> { clips().decoded() }
    }

    @Test
    fun anUnreadableDecodeIsLoggedAndTheNextCallTriesAgain() = runTest {
        val clips = clips()
        unreadable = true
        clips.decodeAhead()
        runCurrent()
        assertTrue(log.single().startsWith("FIXED CLIPS UNREADABLE: ring.m4a decoded to no audio"), "$log")
        unreadable = false
        assertEquals(fillerIn(OttoVoice.Standard), clips.ready().filler())
        assertEquals(2, loads.size)
    }

    @Test
    fun aCallFailsLoudlyWhileTheClipsStayUnreadable() = runTest {
        val clips = clips()
        unreadable = true
        assertFailsWith<IllegalStateException> { clips.ready() }
    }

    @Test
    fun onlyTheChosenVoiceIsDecodedAheadOfTheFirstCall() = runTest {
        voice.value = OttoVoice.Singaporean
        clips().decodeAhead()
        runCurrent()
        assertEquals(listOf(OttoVoice.Singaporean), loads)
    }

    @Test
    fun aRunningCallStaysOnTheOldVoiceUntilTheNewOneIsDecodedThenFollows() = runTest {
        val clips = clips()
        clips.decodeAhead()
        val call = clips.ready()
        val before = call.filler()

        voice.value = OttoVoice.Singaporean
        assertEquals(fillerIn(OttoVoice.Standard), call.filler())
        runCurrent()

        val after = call.filler()
        assertEquals(fillerIn(OttoVoice.Singaporean), after)
        assertContentEquals(audioIn(OttoVoice.Singaporean), call.sounds.pcm(after))
        assertContentEquals(audioIn(OttoVoice.Standard), call.sounds.pcm(before), "a clip picked just before the switch must still play")
    }

    @Test
    fun switchingBackDecodesNothingAgain() = runTest {
        val clips = clips()
        clips.decodeAhead()
        val call = clips.ready()
        for (chosen in listOf(OttoVoice.Singaporean, OttoVoice.Standard, OttoVoice.Singaporean)) {
            voice.value = chosen
            runCurrent()
            assertEquals(fillerIn(chosen), call.filler())
        }
        assertEquals(listOf(OttoVoice.Standard, OttoVoice.Singaporean), loads)
    }

    @Test
    fun aRunningCallKeepsTheOldVoiceWhenTheNewOneIsUnreadableAndTheNextCallTriesAgain() = runTest {
        val clips = clips()
        clips.decodeAhead()
        val call = clips.ready()
        unreadable = true
        voice.value = OttoVoice.Singaporean
        runCurrent()
        assertEquals(fillerIn(OttoVoice.Standard), call.filler())

        unreadable = false
        assertEquals(fillerIn(OttoVoice.Singaporean), clips.ready().filler())
    }
}
