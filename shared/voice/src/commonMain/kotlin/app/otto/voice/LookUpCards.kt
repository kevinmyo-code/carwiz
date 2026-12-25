package app.otto.voice

import app.otto.model.LeakingFluid
import app.otto.model.rounded

internal object LookUpCards {
    fun causes(playbook: PlaybookFacts): CallCard = CallCard.Facts(
        FactTopic.Causes,
        listOfNotNull(playbook.code, playbook.meaning).joinToString(": "),
        playbook.causes.mapIndexed { index, cause -> CardLine.Point(titled(cause), number = index + 1) } +
            CardLine.Fact("Cost at a shop", "${PlaybookReport.dollars(playbook.costLowUsd)} to ${PlaybookReport.dollars(playbook.costHighUsd)}"),
        note = playbook.fix,
    )

    fun reports(lookup: PlaybookLookup.NoPlaybook): List<CallCard> {
        val known = (lookup.bulletins + lookup.ownerReports).ifEmpty { return emptyList() }
        return listOf(
            CallCard.Facts(
                FactTopic.Causes,
                "${lookup.code.code}: ${lookup.code.meaning}",
                known.mapIndexed { index, report -> CardLine.Step(index + 1, report.finding) },
            ),
        )
    }

    fun guideForStoredCode(car: CarSnapshot, guides: List<GuideFacts>): List<CallCard> {
        val codes = car.codesRead.map { it.code }.toSet()
        return listOfNotNull(guides.singleOrNull { fit -> CodeMention.codesIn(fit.signs).any { it in codes } }?.let(::guide))
    }

    fun guide(guide: GuideFacts): CallCard = CallCard.Facts(
        FactTopic.RepairGuide,
        guide.title,
        listOfNotNull(
            CardLine.Fact("Difficulty", titled(guide.difficulty.spoken)),
            CardLine.Fact("Time", titled(guide.time)),
            guide.parts.takeIf { it.isNotEmpty() }?.let { CardLine.Point("Parts", it.joinToString("\n")) },
            guide.tools.takeIf { it.isNotEmpty() }?.let { CardLine.Point("Tools", it.joinToString("\n")) },
            guide.cautions.takeIf { it.isNotEmpty() }?.let { CardLine.Point("Cautions", it.joinToString("\n")) },
        ) + guide.steps.mapIndexed { index, step -> CardLine.Step(index + 1, step) },
    )

    fun fluidLeak(fluid: LeakingFluid, spots: List<FluidLeakFacts>): CallCard = CallCard.Facts(
        FactTopic.FluidLeak,
        titled(fluid.words.spoken),
        spots.mapIndexed { index, spot -> CardLine.Point(titled(spot.part), spot.look, index + 1) },
        note = fluid.words.warning,
    )

    fun port(vehicle: VehicleKey, location: PortLocation): List<CallCard> {
        val where = when (location) {
            is PortLocation.Found -> CardLine.Point(titled(location.where))
            is PortLocation.NoObd2Port -> CardLine.Point("No OBD-II port", titled(location.instead))
            PortLocation.NotInTable -> return emptyList()
        }
        return listOf(CallCard.Facts(FactTopic.ObdPort, vehicle.spoken, listOf(where)))
    }

    fun recalls(vehicle: VehicleKey, lookup: KnowledgeLookup): List<CallCard> {
        val recalls = (lookup as? KnowledgeLookup.Found)?.pack?.recalls?.takeIf { it.isNotEmpty() } ?: return emptyList()
        val listed = recalls.sortedByDescending { it.parkIt || it.parkOutside }.take(KnownIssuesReport.MOST_RECALLS)
        val count = if (recalls.size == 1) "1 recall" else "${recalls.size} recalls"
        return listOf(
            CallCard.Facts(
                FactTopic.Recalls,
                "$count for the ${vehicle.spoken}",
                listed.map { CardLine.Point(it.component, listOfNotNull(parking(it), it.summary).joinToString(" ")) },
                note = "Not every car is included. Check your VIN with a dealer.",
            ),
        )
    }

    private fun parking(recall: RecallCampaign): String? = when {
        recall.parkIt -> "Do not drive."
        recall.parkOutside -> "Park outside."
        else -> null
    }

    fun monitorTests(results: TestResults): List<CallCard> {
        val reported = results as? TestResults.Reported ?: return emptyList()
        val misfires = reported.misfires.mapNotNull { cylinder ->
            cylinder.thisDrive?.takeIf { it > 0 }?.let { CardLine.Fact("Cylinder ${cylinder.cylinder} misfires", "$it") }
        }
        val tests = reported.tests.sortedByDescending { it.outcome }.map { CardLine.Fact(titled("${it.monitor}, ${it.test}"), said(it.outcome)) }
        if (misfires.isEmpty() && tests.isEmpty()) return emptyList()
        val failed = reported.tests.count { it.outcome == TestOutcome.Failed }
        val title = when {
            failed > 0 -> "$failed failed"
            misfires.isNotEmpty() -> "Misfires counted"
            else -> "None failed"
        }
        return listOf(CallCard.Facts(FactTopic.MonitorTests, title, misfires + tests))
    }

    private fun said(outcome: TestOutcome): String = when (outcome) {
        TestOutcome.NotRunYet -> "Not run yet"
        TestOutcome.PassedWithNoLimit, TestOutcome.PassedWithMargin -> "Passed"
        TestOutcome.PassedCloseToLimit -> "Close to limit"
        TestOutcome.Failed -> "Failed"
    }

    fun drives(read: RecordedDrives): List<CallCard> {
        val recorded = read as? RecordedDrives.Recorded ?: return emptyList()
        val days = recorded.driven.sortedByDescending(DrivenDay::date).take(DriveHistoryReport.MOST_DAYS)
        return listOf(CallCard.Facts(FactTopic.PastDrives, "Last ${recorded.days} days", days.map(::drivenDay)))
    }

    private fun drivenDay(day: DrivenDay): CardLine {
        val drives = if (day.drives == 1) "1 drive" else "${day.drives} drives"
        val codes = day.codesSet.takeIf { it.isNotEmpty() }?.joinToString(prefix = "Codes set: ") { it.code }
        val readings = day.readings.map { "${titled(it.name)} ${it.low.rounded(it.decimals, it.signed)} to ${it.high.rounded(it.decimals, it.signed)} ${it.unit}" }
        return CardLine.Point("${CardDates.day(day.date)}, $drives", (listOfNotNull(codes) + readings).joinToString("\n").ifEmpty { null })
    }
}
