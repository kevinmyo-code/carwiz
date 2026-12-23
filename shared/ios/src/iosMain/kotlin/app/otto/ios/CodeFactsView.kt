package app.otto.ios

import app.otto.cartools.CodeFactsShown
import app.otto.cartools.sentence
import app.otto.voice.CarBulletin
import app.otto.voice.GuidedTest
import app.otto.voice.GuidedTestLook
import app.otto.voice.PlaybookFacts
import app.otto.voice.PlaybookLookup
import app.otto.voice.StepLook
import app.otto.voice.TestRun

sealed class CodeFactsView

object CodeFactsLoadingView : CodeFactsView()

class CodeFactsKnownView internal constructor(val playbook: PlaybookView?, val bulletins: List<BulletinView>, val ownerReports: List<BulletinView>) : CodeFactsView()

class PlaybookView internal constructor(
    val alsoCovers: List<String>,
    val causes: List<String>,
    val fix: String,
    val costLowUsd: Int,
    val costHighUsd: Int,
    val test: CodeTestView?,
    val misfire: MisfireCardView?,
    val leaks: LeakHuntCardView?,
)

class BulletinView internal constructor(val finding: String, val source: String)

class CodeTestView internal constructor(val name: String, val steps: List<StepLook>, val outcome: CodeTestOutcomeView)

sealed class CodeTestOutcomeView

class CodeTestCannotRunView internal constructor(val why: String) : CodeTestOutcomeView()

class CodeTestNotWarmView internal constructor(val coolant: String, val warmAt: String) : CodeTestOutcomeView()

class CodeTestStepsLeftView internal constructor(val steps: Int) : CodeTestOutcomeView()

class CodeTestVerdictView internal constructor(val banks: List<BankVerdictView>) : CodeTestOutcomeView()

class BankVerdictView internal constructor(val verdict: String, val measured: String)

internal fun codeFactsView(shown: CodeFactsShown): CodeFactsView = when (shown) {
    CodeFactsShown.Loading -> CodeFactsLoadingView
    is CodeFactsShown.Shown -> when (val lookup = shown.lookup) {
        is PlaybookLookup.NotACode -> CodeFactsKnownView(playbook = null, bulletins = emptyList(), ownerReports = emptyList())
        is PlaybookLookup.NoPlaybook -> CodeFactsKnownView(playbook = null, lookup.bulletins.map(::bulletinView), lookup.ownerReports.map(::bulletinView))
        is PlaybookLookup.Found -> with(lookup.playbook) { CodeFactsKnownView(playbookView(this), bulletins.map(::bulletinView), ownerReports.map(::bulletinView)) }
    }
}

private fun playbookView(facts: PlaybookFacts): PlaybookView = PlaybookView(
    facts.alsoCovers,
    facts.causes.map(String::capitalized),
    facts.fix,
    facts.costLowUsd,
    facts.costHighUsd,
    facts.test?.let(::codeTestView),
    facts.misfire?.let(::misfireView),
    facts.leaks?.let(::leakHuntView),
)

private fun bulletinView(bulletin: CarBulletin): BulletinView = BulletinView(bulletin.finding.capitalized(), bulletin.source.capitalized())

private fun codeTestView(test: GuidedTest): CodeTestView = GuidedTestLook.of(test).let { CodeTestView(it.name, it.steps, outcomeView(test.outcome, it.result)) }

private fun outcomeView(run: TestRun, said: List<String>): CodeTestOutcomeView = when (run) {
    is TestRun.CannotRun -> CodeTestCannotRunView(run.sentence)
    is TestRun.NotWarm -> CodeTestNotWarmView(run.coolant.said, run.warmAt.said)
    is TestRun.StepsLeft -> CodeTestStepsLeftView(run.steps.size)
    is TestRun.Verdict -> CodeTestVerdictView(
        run.banks.zip(said) { bank, line -> BankVerdictView(line, bank.measured.joinToString { "${it.name} ${it.amount.said}" }.capitalized()) },
    )
}
