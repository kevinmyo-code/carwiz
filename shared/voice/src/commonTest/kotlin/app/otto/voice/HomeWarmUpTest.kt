package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class HomeWarmUpTest {
    private val test = TestScope()
    private val lines = mutableListOf<String>()
    private var answer: suspend () -> Preconnect = { Preconnect.Warmed }
    private var preconnects = 0
    private val warmUp = HomeWarmUp(
        {
            preconnects++
            answer()
        },
        test.backgroundScope,
        test.testScheduler.timeSource,
    ) { lines += it }

    @Test
    fun openingHomeWarmsTheSpeechConnectionOnce() = test.runTest {
        warmUp.homeShown()
        runCurrent()
        assertEquals(1, preconnects)
    }

    @Test
    fun homeShownAgainOrRecreatedByARotationInsideTheWindowWarmsNoSecondTime() = test.runTest {
        warmUp.homeShown()
        runCurrent()
        advanceTimeBy(HomeWarmUp.AGAIN_AFTER - 1.milliseconds)
        warmUp.homeShown()
        warmUp.homeShown()
        runCurrent()
        assertEquals(1, preconnects)
    }

    @Test
    fun homeShownWhileTheFirstWarmUpIsStillGoingWarmsNoSecondTime() = test.runTest {
        answer = {
            delay(5_000)
            Preconnect.Warmed
        }
        warmUp.homeShown()
        runCurrent()
        warmUp.homeShown()
        runCurrent()
        assertEquals(1, preconnects)
    }

    @Test
    fun homeShownOnceTheWindowHasPassedWarmsAgain() = test.runTest {
        warmUp.homeShown()
        runCurrent()
        advanceTimeBy(HomeWarmUp.AGAIN_AFTER)
        warmUp.homeShown()
        runCurrent()
        assertEquals(2, preconnects)
    }

    @Test
    fun aWarmUpLogsHowLongItTook() = test.runTest {
        answer = {
            delay(120)
            Preconnect.Warmed
        }
        warmUp.homeShown()
        advanceTimeBy(121.milliseconds)
        assertEquals(listOf("speech_warm done ms=120"), lines)
    }

    @Test
    fun aSkippedWarmUpLogsItsReasonAndNothingElse() = test.runTest {
        answer = { Preconnect.Skipped("no_install_token") }
        warmUp.homeShown()
        runCurrent()
        assertEquals(listOf("speech_warm skipped reason=no_install_token"), lines)
    }

    @Test
    fun aWarmUpTheServerRefusedLogsItsStatusAsAFailure() = test.runTest {
        answer = { Preconnect.Refused(401) }
        warmUp.homeShown()
        runCurrent()
        assertEquals(listOf("speech_warm failed reason=http_401"), lines)
    }

    @Test
    fun aFailedWarmUpLogsOneLineAndThrowsNothingSoTheCallConnectsTheUsualWay() = test.runTest {
        answer = { throw NoNetwork() }
        warmUp.homeShown()
        runCurrent()
        assertEquals(listOf("speech_warm failed reason=NoNetwork"), lines)
        advanceTimeBy(HomeWarmUp.AGAIN_AFTER)
        warmUp.homeShown()
        runCurrent()
        assertEquals(2, preconnects)
    }

    private class NoNetwork : Exception("no network")
}
