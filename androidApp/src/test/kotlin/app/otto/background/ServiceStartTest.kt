package app.otto.background

import app.otto.voice.AudioMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class ServiceStartTest {
    private val work = MutableStateFlow(BackgroundWork.None)
    private val started = mutableListOf<BackgroundWork>()
    private var stops = 0
    private val shown = MutableStateFlow(false)

    @Test
    fun theServiceStartsEachTimeWorkBeginsAndNotOnEachChange() = runTest {
        backgroundScope.launch { keepServiceStarted(work, shown, start = { started += it }, stopped = { stops++ }) }
        runCurrent()
        assertEquals(emptyList(), started)
        work.value = BackgroundWork(call = null, watching = Watching("GTI", "OBDLink CX", connected = true))
        runCurrent()
        work.value = BackgroundWork(AudioMode.Speaker, watching = Watching("GTI", "OBDLink CX", connected = true))
        runCurrent()
        work.value = BackgroundWork.None
        runCurrent()
        work.value = BackgroundWork(AudioMode.Speaker, watching = null)
        runCurrent()
        assertEquals(
            listOf(BackgroundWork(call = null, watching = Watching("GTI", "OBDLink CX", connected = true)), BackgroundWork(AudioMode.Speaker, watching = null)),
            started,
        )
    }

    @Test
    fun workThatStopsIsReportedOncePerStop() = runTest {
        backgroundScope.launch { keepServiceStarted(work, shown, start = { started += it }, stopped = { stops++ }) }
        runCurrent()
        work.value = BackgroundWork(call = null, watching = Watching("GTI", "OBDLink CX", connected = true))
        runCurrent()
        work.value = BackgroundWork.None
        runCurrent()
        assertEquals(2, stops)
    }

    @Test
    fun openingTheAppStartsTheServiceAgainForWorkStillRunning() = runTest {
        backgroundScope.launch { keepServiceStarted(work, shown, start = { started += it }, stopped = { stops++ }) }
        work.value = BackgroundWork(call = null, watching = Watching("GTI", "OBDLink CX", connected = true))
        runCurrent()
        shown.value = true
        runCurrent()
        shown.value = false
        runCurrent()
        assertEquals(List(2) { BackgroundWork(call = null, watching = Watching("GTI", "OBDLink CX", connected = true)) }, started)
    }

    @Test
    fun aChatOnlyCallWithNoLinkStartsTheService() = runTest {
        backgroundScope.launch { keepServiceStarted(work, shown, start = { started += it }, stopped = { stops++ }) }
        work.value = BackgroundWork(AudioMode.ChatOnly, watching = null)
        runCurrent()
        assertEquals(listOf(BackgroundWork(AudioMode.ChatOnly, watching = null)), started)
    }
}
