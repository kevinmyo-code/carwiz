package app.otto.voice

import app.otto.model.MisfireSpot
import app.otto.model.RUN_OUTDOORS

internal object PlaybookReport {
    const val NO_CODE = "No playbook: the code argument is missing. Call it again with the code, such as P0171."

    private val HOW_TO_RUN =
        "How to run the test: give the user one step at a time, in plain words. Ask them to say when they are done, then call " +
            "${OttoTool.CodePlaybook.toolName} again: the app reads the live data and gives the verdict. Rev the engine only parked, in Park " +
            "or Neutral, with a foot on the brake. $RUN_OUTDOORS Never ask the user to rev the engine or to look at the phone while " +
            "driving; while driving, they only hold a steady speed. Use only the thresholds here and never invent others."

    private const val BULLETINS_INTRO =
        "The maker's own bulletins and service manual for this car and code. Give these first, name the maker as the source, and " +
            "for a bulletin say a dealer can check from the VIN whether this car is covered:"

    private const val OWNER_REPORTS_INTRO =
        "What owners and mechanics commonly report for this car and code, on forums and repair sites, not from the maker. Say " +
            "that is where it comes from, never as fact, and have the user run the test before buying parts. Never read the links aloud:"

    private const val HEDGE =
        "The verdict comes from the app's reading of live data. Say so, and say it shows where to look, not that a part has failed."

    fun answer(lookup: PlaybookLookup): ToolAnswer = ToolAnswer.Told(of(lookup), cards(lookup))

    private fun cards(lookup: PlaybookLookup): List<CallCard> {
        val playbook = when (lookup) {
            is PlaybookLookup.NotACode -> return emptyList()
            is PlaybookLookup.NoPlaybook -> return LookUpCards.reports(lookup)
            is PlaybookLookup.Found -> lookup.playbook
        }
        val test = playbook.test?.let { CallCard.GuidedTest(playbook.code, it) }
        val misfire = playbook.misfire?.let(CallCard::Misfire)
        val lastInFront = if (playbook.testComesFirst) listOf(misfire, test) else listOf(test, misfire)
        return (listOf(playbook.leaks?.let(CallCard::LeakHunt)) + lastInFront).filterNotNull().ifEmpty { listOf(LookUpCards.causes(playbook)) }
    }

    private val PlaybookFacts.testComesFirst: Boolean
        get() = misfire?.spot !is MisfireSpot.Moved && (test?.outcome is TestRun.StepsLeft || test?.outcome is TestRun.NotWarm)

    fun of(lookup: PlaybookLookup): String = when (lookup) {
        is PlaybookLookup.NotACode ->
            "No playbook: \"${lookup.said}\" is not a trouble code like P0171. Ask the user to read the code again, letter by letter."
        is PlaybookLookup.NoPlaybook -> noPlaybook(lookup)
        is PlaybookLookup.Found -> found(lookup.playbook)
    }

    private fun noPlaybook(lookup: PlaybookLookup.NoPlaybook): String {
        val missing = "No checked playbook for ${lookup.code.code}, ${lookup.code.meaning}."
        val answerWith = ScanFacts.noteOn(lookup.code.source) ?: "Answer from general knowledge, and say it is general advice, not a checked playbook."
        val known = known(lookup.bulletins, lookup.ownerReports)
        if (known.isEmpty()) return "$missing $answerWith"
        return (listOf(missing) + known + "For anything these do not cover: $answerWith").joinToString("\n")
    }

    private fun known(bulletins: List<CarBulletin>, ownerReports: List<CarBulletin>): List<String> =
        listed(BULLETINS_INTRO, bulletins) + listed(OWNER_REPORTS_INTRO, ownerReports)

    private fun found(playbook: PlaybookFacts): String = buildList {
        add("The app's checked playbook for ${playbook.code}${playbook.meaning?.let { ", $it" }.orEmpty()}.")
        if (playbook.alsoCovers.isNotEmpty()) add("The same playbook covers ${playbook.alsoCovers.joinToString()}.")
        addAll(known(playbook.bulletins, playbook.ownerReports))
        add("Likely causes, most likely first:")
        playbook.causes.forEachIndexed { index, cause -> add("${index + 1}. $cause") }
        add("Fix: ${playbook.fix}")
        add("Rough US cost at a shop, parts and labor: ${dollars(playbook.costLowUsd)} to ${dollars(playbook.costHighUsd)}. Say it is a rough range.")
        playbook.misfire?.let { addAll(MisfireCardFacts.lines(it)) }
        playbook.test?.let { addAll(test(it)) }
    }.joinToString("\n")

    private fun listed(intro: String, notes: List<CarBulletin>): List<String> = if (notes.isEmpty()) emptyList() else buildList {
        add(intro)
        notes.forEach { add("- ${it.finding} (${it.source})") }
    }

    private fun test(test: GuidedTest): List<String> = buildList {
        add("Guided live test, ${test.name}:")
        test.steps.forEachIndexed { index, step -> add("${index + 1}. ${said(step)}") }
        add("Result now: ${outcome(test.outcome, test.steps)}")
        add(HOW_TO_RUN)
        if (test.outcome is TestRun.Verdict) add(HEDGE)
    }

    private fun said(step: TestStep): String = when (step) {
        is TestStep.WarmUp -> "Warm the engine until the coolant reads at least ${step.coolant.said}, by driving or idling for about 10 minutes."
        is TestStep.DriveFirst -> "Drive for at least ${step.minutes} minutes, so the engine has had time to warm up."
        is TestStep.Idle -> "Parked, in Park or Neutral, let the engine idle below ${step.belowRpm} rpm for at least ${step.seconds} seconds."
        is TestStep.ParkedRev ->
            "Parked, in Park or Neutral, with a foot on the brake, hold the engine between ${step.fromRpm} and ${step.toRpm} rpm for at least ${step.seconds} seconds."
        is TestStep.Steady ->
            "Either drive at a steady speed for about a minute, or, parked in Park or Neutral with a foot on the brake, hold the engine " +
                "between ${step.fromRpm} and ${step.toRpm} rpm for at least ${step.seconds} seconds."
        is TestStep.Cruise -> "Drive at a steady speed of at least ${step.atLeast.said} for at least ${step.seconds} seconds, on a road where that is safe."
    }

    private fun outcome(run: TestRun, steps: List<TestStep>): String = when (run) {
        is TestRun.CannotRun -> "the test cannot run: ${run.reason}. Do not guess a result; give the causes and the fix."
        is TestRun.NotWarm ->
            "not ready: the coolant reads ${run.coolant.said}, and the test needs at least ${run.warmAt.said}. Ask the user to warm the engine up first. " +
                "If it stays that cold after 15 minutes of driving, say the test has to wait, because the engine reads cold, and that a " +
                "thermostat stuck open is the likeliest cause, after a check of the coolant level and the temperature sensor."
        is TestRun.StepsLeft ->
            "not done yet: the last few minutes of live data do not show step ${run.steps.joinToString(" or ") { "${steps.indexOf(it) + 1}" }}."
        is TestRun.Verdict -> "verdict from the live data:\n" + run.banks.joinToString("\n") { bank ->
            "- ${bank.where}: ${bank.said} (${bank.measured.joinToString { "${it.name} ${it.amount.said}" }})"
        }
    }

    fun dollars(usd: Int): String = "$" + usd.toString().reversed().chunked(3).joinToString(",").reversed()
}
