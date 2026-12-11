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

    @Test
    fun theServiceStartsEachTimeWorkBeginsAndNotOnEachChange() = runTest {
        backgroundScope.launch { keepServiceStarted(work, start = { started += it }, stopped = { stops++ }) }
        runCurrent()
        assertEquals(emptyList(), started)
        work.value = BackgroundWork(call = null, watching = "GTI")
        runCurrent()
        work.value = BackgroundWork(AudioMode.Speaker, watching = "GTI")
        runCurrent()
        work.value = BackgroundWork.None
        runCurrent()
        work.value = BackgroundWork(AudioMode.Speaker, watching = null)
        runCurrent()
        assertEquals(
            listOf(BackgroundWork(call = null, watching = "GTI"), BackgroundWork(AudioMode.Speaker, watching = null)),
            started,
        )
    }

    @Test
    fun workThatStopsIsReportedOncePerStop() = runTest {
        backgroundScope.launch { keepServiceStarted(work, start = { started += it }, stopped = { stops++ }) }
        runCurrent()
        work.value = BackgroundWork(call = null, watching = "GTI")
        runCurrent()
        work.value = BackgroundWork.None
        runCurrent()
        assertEquals(2, stops)
    }

    @Test
    fun aChatOnlyCallWithNoLinkStartsNothing() = runTest {
        backgroundScope.launch { keepServiceStarted(work, start = { started += it }, stopped = { stops++ }) }
        work.value = BackgroundWork(AudioMode.ChatOnly, watching = null)
        runCurrent()
        assertEquals(emptyList(), started)
    }
}
