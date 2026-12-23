package app.otto.cartools

import app.otto.garage.CallRead
import app.otto.garage.ScreenRead
import app.otto.model.CarId
import app.otto.voice.TestOutcome
import app.otto.voice.TestResults
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TestResultsShown {
    data object Reading : TestResultsShown

    data class Shown(val results: TestResults, val canReadAgain: Boolean) : TestResultsShown
}

class TestResultsPage(val car: CarId, screen: CoroutineScope, private val reads: CarCheckReads) {
    private val timesAsked = MutableStateFlow(0)

    val shown: StateFlow<TestResultsShown> = channelFlow {
        launch { reads.readFor(setOf(ScreenRead.MonitorTests)) }
        combine(reads.sightOf(car), reads.onACall, timesAsked) { sight, calling, _ -> sight to calling }.collectLatest { (sight, calling) ->
            var answered = false
            reads.testsNow.collect {
                val next = resultsSeen(sight, calling)
                if (next == TestResultsShown.Reading && answered) return@collect
                answered = next is TestResultsShown.Shown
                send(next)
            }
        }
    }.stateIn(screen, SharingStarted.WhileSubscribed(), TestResultsShown.Reading)

    fun readAgain() {
        if ((shown.value as? TestResultsShown.Shown)?.canReadAgain != true) return
        reads.readTestsAgain()
        timesAsked.update { it + 1 }
    }

    private fun resultsSeen(sight: AdapterSight, calling: Boolean): TestResultsShown {
        val tests = reads.testsSeen(sight)
        return when {
            sight is AdapterSight.Elsewhere -> TestResultsShown.Shown(TestResults.Unavailable(sight.why), canReadAgain = false)
            sight == AdapterSight.OnThisCar && tests !is CallRead.Done -> TestResultsShown.Reading
            else -> TestResultsShown.Shown(testResults(tests, reads.units()).worstFirst(), canReadAgain = sight == AdapterSight.OnThisCar && !calling)
        }
    }
}

internal fun TestResults.worstFirst(): TestResults =
    if (this is TestResults.Reported) copy(tests = tests.sortedBy { it.outcome.urgency }) else this

private val TestOutcome.urgency: Int
    get() = when (this) {
        TestOutcome.Failed -> 0
        TestOutcome.PassedCloseToLimit -> 1
        TestOutcome.PassedWithMargin, TestOutcome.PassedWithNoLimit, TestOutcome.NotRunYet -> 2
    }
