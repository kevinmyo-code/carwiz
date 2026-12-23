package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.cartools.sentence
import app.otto.theme.OttoTheme
import app.otto.voice.CallCard
import app.otto.voice.CarBulletin
import app.otto.voice.GuidedTest
import app.otto.voice.GuidedTestLook
import app.otto.voice.PlaybookFacts
import app.otto.voice.PlaybookLookup
import app.otto.voice.TestRun

fun LazyListScope.codeFacts(lookup: PlaybookLookup) = when (lookup) {
    is PlaybookLookup.NotACode -> item { NoPlaybookBlock() }
    is PlaybookLookup.NoPlaybook -> {
        item { NoPlaybookBlock() }
        findings(lookup.bulletins, lookup.ownerReports)
    }
    is PlaybookLookup.Found -> with(lookup.playbook) {
        item { CausesBlock(causes) }
        item { FixBlock(this@with) }
        test?.let { item { CodeTestBlock(it) } }
        misfire?.let { item { MisfireCard(CallCard.Misfire(it)) } }
        leaks?.let { item { LeakHuntCard(CallCard.LeakHunt(it)) } }
        findings(bulletins, ownerReports)
    }
}

private fun LazyListScope.findings(bulletins: List<CarBulletin>, ownerReports: List<CarBulletin>) {
    if (bulletins.isNotEmpty()) item { FindingsBlock(stringResource(R.string.code_bulletins), bulletins) }
    if (ownerReports.isNotEmpty()) item { FindingsBlock(stringResource(R.string.code_owner_reports), ownerReports) }
}

@Composable
private fun NoPlaybookBlock() {
    Block { Text(stringResource(R.string.code_no_playbook), style = OttoTheme.type.body, color = OttoTheme.colors.ink) }
}

@Composable
private fun CausesBlock(causes: List<String>) {
    ListBlock(head = stringResource(R.string.code_causes)) {
        Ruled(causes.withIndex().toList()) { (at, cause) -> NumberedRow(at + 1, cause.replaceFirstChar { it.titlecase() }, detail = null) }
    }
}

@Composable
private fun FixBlock(facts: PlaybookFacts) {
    Block(head = stringResource(R.string.code_fix)) {
        Text(facts.fix, style = OttoTheme.type.body, color = OttoTheme.colors.ink)
        Text(stringResource(R.string.code_fix_cost, facts.costLowUsd, facts.costHighUsd), style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
        if (facts.alsoCovers.isNotEmpty()) Muted(stringResource(R.string.code_also_covers, facts.alsoCovers.joinToString()))
    }
}

@Composable
private fun CodeTestBlock(test: GuidedTest) {
    val look = remember(test) { GuidedTestLook.of(test) }
    Block(head = stringResource(R.string.code_test)) {
        Text(look.name, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        TestSteps(look.steps)
        when (val run = test.outcome) {
            is TestRun.CannotRun -> OutcomeLine(run.sentence)
            is TestRun.NotWarm -> OutcomeLine(stringResource(R.string.code_test_not_warm, run.coolant.said, run.warmAt.said))
            is TestRun.StepsLeft -> OutcomeLine(pluralStringResource(R.plurals.code_test_steps_left, run.steps.size, run.steps.size))
            is TestRun.Verdict -> run.banks.zip(look.result) { bank, line ->
                Column {
                    OutcomeLine(line)
                    Muted(bank.measured.joinToString { "${it.name} ${it.amount.said}" }.replaceFirstChar { it.titlecase() })
                }
            }
        }
    }
}

@Composable
private fun OutcomeLine(text: String) {
    Text(text, style = OttoTheme.type.body, color = OttoTheme.colors.ink)
}

@Composable
private fun FindingsBlock(head: String, findings: List<CarBulletin>) {
    ListBlock(head = head) {
        Ruled(findings) { FindingRow(it) }
    }
}

@Composable
private fun FindingRow(finding: CarBulletin) {
    Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(finding.finding.replaceFirstChar { it.titlecase() }, style = OttoTheme.type.body, color = OttoTheme.colors.ink)
        Muted(finding.source.replaceFirstChar { it.titlecase() })
    }
}
