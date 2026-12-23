package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.CodeLane
import app.otto.garage.EarlierCode
import app.otto.garage.FixVerdict
import app.otto.garage.HealthNote
import app.otto.garage.HealthRepair
import app.otto.garage.HealthTimeline
import app.otto.garage.HealthWindow

@Composable
fun healthSections(timeline: HealthTimeline, make: String?): List<PrintedSection> = listOfNotNull(
    PrintedSection(
        head = windowLine(stringResource(R.string.share_health_head), timeline.window),
        note = null,
        rows = listOf(
            PrintedFact.Line(headlineText(timeline.headline, timeline.window)),
            PrintedFact.Line(buyersNote(timeline.note, timeline.window)),
        ) + lightRows(timeline) + timeline.codes.map { laneRow(it, make, timeline.window) },
    ),
    timeline.repairs.takeIf { it.isNotEmpty() }?.let { repairs ->
        PrintedSection(stringResource(R.string.health_repairs), note = null, rows = repairs.map { repairRow(it, timeline.window) })
    },
    timeline.earlier.takeIf { it.isNotEmpty() }?.let { earlier ->
        PrintedSection(stringResource(R.string.health_earlier), note = null, rows = earlier.map { earlierRow(it, make) })
    },
)

@Composable
private fun buyersNote(note: HealthNote, window: HealthWindow): String {
    val day = window.day(note.at)
    return when (note) {
        is HealthNote.StillChecking -> stringResource(R.string.share_health_checking, day, note.monitors.complete, note.monitors.supported)
        is HealthNote.NotAllRead -> stringResource(R.string.share_health_not_read, day)
        is HealthNote.Cleared -> stringResource(if (note.confirmed) R.string.share_health_cleared else R.string.share_health_not_cleared, day)
        is HealthNote.AllClear, is HealthNote.NoMonitors, is HealthNote.CodesFound, is HealthNote.EngineLightNoCodes -> noteText(note, window)
    }
}

@Composable
private fun lightRows(timeline: HealthTimeline): List<PrintedFact> {
    if (timeline.engineLight.isEmpty()) return emptyList()
    val on = stringResource(R.string.health_spoken_on)
    val light = stringResource(R.string.health_light)
    return listOf(PrintedFact.Line((listOf(light) + timeline.engineLight.map { spokenSpan(on, it, timeline.window) }).joinToString(". ")))
}

@Composable
private fun laneRow(lane: CodeLane, make: String?, window: HealthWindow): PrintedFact {
    val spans = lane.spans.map { spokenSpan(kindName(it), it.span, window) }
    return PrintedFact.Code(lane.code.value, (listOf(printedMeaning(lane.code, make).removeSuffix(".")) + spans).joinToString(". "), endText(lane.end, window))
}

@Composable
private fun earlierRow(earlier: EarlierCode, make: String?): PrintedFact =
    PrintedFact.Code(earlier.code.value, printedMeaning(earlier.code, make), stringResource(R.string.health_last_seen, dayText(earlier.lastSeen)))

@Composable
private fun repairRow(repair: HealthRepair, window: HealthWindow): PrintedFact =
    PrintedFact.Line(stringResource(R.string.share_repair, shortDoneText(repair.done), repairName(repair.name), buyersVerdict(repair.verdict, window)))

@Composable
private fun buyersVerdict(verdict: FixVerdict, window: HealthWindow): String = when (verdict) {
    FixVerdict.DriverSaysWorked -> stringResource(R.string.share_owner_said_worked)
    FixVerdict.DriverSaysFailed -> stringResource(R.string.share_owner_said_failed)
    is FixVerdict.TooSoon -> stringResource(R.string.health_too_soon)
    is FixVerdict.StayedAway, is FixVerdict.CameBack, is FixVerdict.CameBackLater -> verdictText(verdict, window)
}
