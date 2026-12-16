package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class RadioSignalsTest {
    @Test
    fun onlyAnAllowedRadioThatIsOnOrSettlingIsReady() {
        val table = RadioPermission.entries.flatMap { permission -> RadioPower.entries.map { power -> Triple(permission, power, radioReadiness(permission, power)) } }
        val ready = table.filter { it.third == RadioReadiness.Ready }.map { it.first to it.second }
        assertEquals(listOf(RadioPermission.Allowed to RadioPower.Settling, RadioPermission.Allowed to RadioPower.On), ready)
    }

    @Test
    fun aMissingPermissionWinsOverBluetoothOff() {
        assertEquals(RadioReadiness.NotAllowed, radioReadiness(RadioPermission.Refused, RadioPower.Off))
        assertEquals(RadioReadiness.NotAllowed, radioReadiness(RadioPermission.NotAsked, RadioPower.Off))
        assertEquals(RadioReadiness.Off, radioReadiness(RadioPermission.Allowed, RadioPower.Off))
    }

    @Test
    fun settledWaitsForTheRadioToReportItsPower() = runTest {
        val signals = RadioSignals { RadioPermission.Allowed }
        launch {
            delay(1.seconds)
            signals.powered(RadioPower.Off)
        }
        assertEquals(RadioReadiness.Off, signals.settled(within = 5.seconds))
        assertEquals(1.seconds.inWholeMilliseconds, testScheduler.currentTime)
    }

    @Test
    fun settledStopsWaitingAfterItsTime() = runTest {
        val signals = RadioSignals { RadioPermission.Allowed }
        assertEquals(RadioReadiness.Ready, signals.settled(within = 5.seconds))
        assertEquals(5.seconds.inWholeMilliseconds, testScheduler.currentTime)
    }

    @Test
    fun settledDoesNotWaitWithoutPermission() = runTest {
        val signals = RadioSignals { RadioPermission.NotAsked }
        assertEquals(RadioReadiness.NotAllowed, signals.settled(within = 5.seconds))
        assertEquals(0, testScheduler.currentTime)
    }

    @Test
    fun answeredWaitsForThePromptAndReadsThePermissionAfterIt() = runTest {
        var permission = RadioPermission.NotAsked
        val signals = RadioSignals { permission }
        val answer = async { signals.answered(within = 60.seconds) }
        delay(30.seconds)
        permission = RadioPermission.Refused
        signals.powered(RadioPower.Off)
        assertEquals(RadioAnswer.Given(RadioPermission.Refused), answer.await())
    }

    @Test
    fun answeredReportsAnUnansweredPromptWhenItsTimeRunsOut() = runTest {
        val signals = RadioSignals { RadioPermission.NotAsked }
        assertEquals(RadioAnswer.Unanswered(60.seconds), signals.answered(within = 60.seconds))
        assertEquals(60.seconds.inWholeMilliseconds, testScheduler.currentTime)
    }
}
