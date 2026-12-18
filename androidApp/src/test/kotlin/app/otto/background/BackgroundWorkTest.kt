package app.otto.background

import android.content.pm.ServiceInfo
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.ScanProblem
import app.otto.model.CarId
import app.otto.ui.RecordingRouting
import app.otto.ui.RecordingSpeaker
import app.otto.ui.carTools
import app.otto.ui.fakeVendors
import app.otto.ui.noGuestReads
import app.otto.ui.oneClipEach
import app.otto.ui.rememberNothing
import app.otto.voice.AudioMode
import app.otto.voice.CallAudio
import app.otto.voice.CallLog
import app.otto.voice.CurrentCall
import app.otto.voice.Microphone
import app.otto.voice.NoKnowledge
import app.otto.voice.OttoCall
import app.otto.voice.VoiceLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class BackgroundWorkTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val link = MutableStateFlow<LinkState>(LinkState.Idle)
    private val garage = MutableStateFlow<Garage?>(Garage().add(CarId("gti"), "GTI"))

    private fun TestScope.calls() = CurrentCall(backgroundScope, { mode, _ -> call(mode) }, VoiceLog {}, forgetLeftoverShot = {}, keep = {}, now = { Instant.DISTANT_PAST })

    private fun call(mode: AudioMode) = OttoCall(
        mode,
        CallAudio(Microphone { emptyFlow() }, RecordingSpeaker(), RecordingRouting()),
        fakeVendors(),
        oneClipEach(),
        carTools(),
        noGuestReads,
        NoKnowledge,
        rememberNothing,
        CallLog(VoiceLog {}),
        { TimeZone.UTC },
    )

    private fun TestScope.work(calls: CurrentCall) =
        backgroundWork(calls.call, link, garage).stateIn(backgroundScope, SharingStarted.Eagerly, BackgroundWork.None)

    @Test
    fun nothingRunsWithNoCallAndNoLink() = runTest {
        val work = work(calls())
        runCurrent()
        assertEquals(BackgroundWork.None, work.value)
        assertFalse(work.value.running)
    }

    @Test
    fun aSpokenCallNeedsTheMicrophone() = runTest {
        val calls = calls()
        val work = work(calls)
        calls.start(AudioMode.Speaker)
        runCurrent()
        assertEquals(BackgroundWork(AudioMode.Speaker, watching = null), work.value)
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE, work.value.serviceTypes)
    }

    @Test
    fun endingTheCallDropsTheMicrophoneAndKeepsWatchingTheCar() = runTest {
        val calls = calls()
        val work = work(calls)
        link.value = LinkState.Connected(obdLink)
        calls.start(AudioMode.Handset)
        runCurrent()
        assertEquals(
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
            work.value.serviceTypes,
        )
        calls.end()
        runCurrent()
        assertEquals(BackgroundWork(call = null, watching = Watching("GTI", "OBDLink CX", connected = true)), work.value)
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE, work.value.serviceTypes)
    }

    @Test
    fun aHeldLinkIsWatchedThroughReconnects() = runTest {
        val work = work(calls())
        link.value = LinkState.Connecting(obdLink)
        runCurrent()
        assertEquals("GTI", work.value.watching?.car)
        link.value = LinkState.Reconnecting(obdLink, attempt = 4)
        runCurrent()
        assertEquals("GTI", work.value.watching?.car)
        assertTrue(work.value.running)
    }

    @Test
    fun theWatchNamesTheAdapterAndSaysWhetherItIsConnected() = runTest {
        val work = work(calls())
        val unnamed = NearbyAdapter("00:22", null)
        val expected = listOf(
            LinkState.Connecting(obdLink) to Watching("GTI", "OBDLink CX", connected = false),
            LinkState.Connected(obdLink) to Watching("GTI", "OBDLink CX", connected = true),
            LinkState.Reconnecting(obdLink, attempt = 2) to Watching("GTI", "OBDLink CX", connected = false),
            LinkState.Paused(obdLink) to Watching("GTI", "OBDLink CX", connected = false),
            LinkState.Reconnecting(unnamed, attempt = 1) to Watching("GTI", "00:22", connected = false),
        )
        val seen = expected.map { (state, _) ->
            link.value = state
            runCurrent()
            state to work.value.watching
        }
        assertEquals(expected, seen)
    }

    @Test
    fun aLostOrReleasedLinkStopsTheWatch() = runTest {
        val work = work(calls())
        link.value = LinkState.Connected(obdLink)
        runCurrent()
        link.value = LinkState.Lost(obdLink, ScanProblem.NotAnAdapter)
        runCurrent()
        assertEquals(BackgroundWork.None, work.value)
        link.value = LinkState.Connected(obdLink)
        runCurrent()
        link.value = LinkState.Idle
        runCurrent()
        assertEquals(BackgroundWork.None, work.value)
    }

    @Test
    fun anAsleepLinkStopsTheWatchAndTheService() = runTest {
        val work = work(calls())
        link.value = LinkState.Reconnecting(obdLink, attempt = 9)
        runCurrent()
        assertTrue(work.value.running)
        link.value = LinkState.Asleep(obdLink)
        runCurrent()
        assertEquals(BackgroundWork.None, work.value)
        assertFalse(work.value.running)
    }

    @Test
    fun aCallKeepsOnlyTheMicrophoneWhileTheLinkIsAsleep() = runTest {
        val calls = calls()
        val work = work(calls)
        link.value = LinkState.Asleep(obdLink)
        calls.start(AudioMode.Speaker)
        runCurrent()
        assertEquals(BackgroundWork(AudioMode.Speaker, watching = null), work.value)
    }

    @Test
    fun withNoCarSavedTheWatchNamesTheAdapter() = runTest {
        garage.value = Garage()
        val work = work(calls())
        link.value = LinkState.Connected(obdLink)
        runCurrent()
        assertEquals("OBDLink CX", work.value.watching?.car)
    }

    @Test
    fun withAnotherCarPickedTheWatchNamesTheAdapterAndNotTheGarageCar() = runTest {
        garage.value = garage.value?.selectAnotherCar()
        val work = work(calls())
        link.value = LinkState.Connected(obdLink)
        runCurrent()
        assertEquals("OBDLink CX", work.value.watching?.car)
    }

    @Test
    fun aChatOnlyCallKeepsNothingRunningUnlessTheLinkIsHeld() = runTest {
        val calls = calls()
        val work = work(calls)
        calls.start(AudioMode.ChatOnly)
        runCurrent()
        assertFalse(work.value.running)
        link.value = LinkState.Connected(obdLink)
        runCurrent()
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE, work.value.serviceTypes)
        assertEquals(AudioMode.ChatOnly, work.value.call)
    }
}
