package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.cartools.TestResultsShown
import app.otto.cartools.sentence
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.TestOutcome
import app.otto.voice.TestResult
import app.otto.voice.TestResults
import app.otto.voice.plain

@Composable
fun TestResultsScreen(shown: TestResultsShown, onReadAgain: () -> Unit, onAdapter: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    CheckPageBody(
        stringResource(R.string.own_tests),
        stringResource(R.string.own_tests_line),
        onBack,
        modifier,
        foot = { ReadAgainFoot(enabled = (shown as? TestResultsShown.Shown)?.canReadAgain == true, onReadAgain) },
    ) {
        when (shown) {
            TestResultsShown.Reading -> item { WaitingBlock(stringResource(R.string.own_tests_reading)) }
            is TestResultsShown.Shown -> when (val results = shown.results) {
                TestResults.OlderProtocol -> item { NoTestsBlock(stringResource(R.string.own_tests_older_car)) }
                TestResults.NoneReported -> item { NoTestsBlock(stringResource(R.string.own_tests_none)) }
                is TestResults.Unavailable -> item { NoTestsBlock(results.sentence, onAdapter.takeUnless { shown.canReadAgain }) }
                is TestResults.Reported -> {
                    if (results.misfires.isNotEmpty() || results.misfireTotal != null) item { MisfireCountsBlock(results) }
                    if (results.tests.isNotEmpty()) item { SystemTestsBlock(results.tests) }
                    if (results.notRead.isNotEmpty()) item { Note(stringResource(R.string.own_tests_not_read, results.notRead.joinToString())) }
                }
            }
        }
    }
}

@Composable
private fun ReadAgainFoot(enabled: Boolean, onReadAgain: () -> Unit) {
    Foot {
        CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
            SecondButton(stringResource(R.string.own_tests_read_again), onReadAgain, Modifier.fillMaxWidth(), enabled)
        }
    }
}

@Composable
private fun NoTestsBlock(text: String, onAdapter: (() -> Unit)? = null) {
    Block {
        Text(text, style = OttoTheme.type.body, color = OttoTheme.colors.ink)
        onAdapter?.let { OpenAdapterButton(it) }
    }
}

@Composable
private fun MisfireCountsBlock(results: TestResults.Reported) {
    ListBlock(head = stringResource(R.string.own_tests_misfires)) {
        Ruled(results.misfires) { NamedRow(stringResource(R.string.own_tests_cylinder, it.cylinder), misfireLine(it.thisDrive, it.lastTenAverage)) }
        results.misfireTotal?.let {
            if (results.misfires.isNotEmpty()) Rule()
            NamedRow(stringResource(R.string.own_tests_all_cylinders), misfireLine(it.thisDrive, it.lastTenAverage))
        }
    }
}

@Composable
private fun misfireLine(thisDrive: Int?, lastTen: Int?): String = listOfNotNull(
    thisDrive?.let { stringResource(R.string.own_tests_this_drive, it) },
    lastTen?.let { stringResource(R.string.own_tests_last_ten, it) },
).joinToString(PARTS_APART).ifEmpty { stringResource(R.string.own_tests_not_counted) }

@Composable
private fun SystemTestsBlock(tests: List<TestResult>) {
    ListBlock(head = stringResource(R.string.own_tests_system)) { Ruled(tests) { SystemTestRow(it) } }
}

@Composable
private fun SystemTestRow(result: TestResult) {
    val tone = if (result.outcome == TestOutcome.Failed) OttoTheme.colors.fault else OttoTheme.colors.ink
    Column(Modifier.fillMaxWidth().padding(vertical = OttoSpace.row).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Text(result.test.replaceFirstChar { it.titlecase() }, Modifier.padding(end = OttoSpace.near), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            Text(stringResource(outcomeWord(result.outcome)), style = OttoTheme.type.label, color = tone)
        }
        Muted(result.monitor.replaceFirstChar { it.titlecase() })
        if (result.outcome != TestOutcome.NotRunYet) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                Text(listOfNotNull(plain(result.value), result.unit).joinToString(" "), Modifier.padding(end = OttoSpace.near), style = OttoTheme.type.strong, color = tone)
                limitText(result)?.let { Muted(it) }
            }
        }
    }
}

@Composable
private fun limitText(result: TestResult): String? {
    val lowest = result.lowest?.let(::plain)
    val highest = result.highest?.let(::plain)
    return when {
        lowest != null && highest != null -> stringResource(R.string.own_tests_limits, lowest, highest)
        lowest != null -> stringResource(R.string.own_tests_lowest, lowest)
        highest != null -> stringResource(R.string.own_tests_highest, highest)
        else -> null
    }
}

@StringRes
private fun outcomeWord(outcome: TestOutcome): Int = when (outcome) {
    TestOutcome.Failed -> R.string.own_tests_failed
    TestOutcome.PassedCloseToLimit -> R.string.own_tests_close
    TestOutcome.PassedWithMargin, TestOutcome.PassedWithNoLimit -> R.string.own_tests_passed
    TestOutcome.NotRunYet -> R.string.own_tests_not_run
}
