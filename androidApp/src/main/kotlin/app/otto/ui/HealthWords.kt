package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.CodeLane
import app.otto.garage.CodeSpan
import app.otto.garage.FixVerdict
import app.otto.garage.HealthHeadline
import app.otto.garage.HealthNote
import app.otto.garage.HealthSpan
import app.otto.garage.HealthTick
import app.otto.garage.HealthTicks
import app.otto.garage.HealthWindow
import app.otto.garage.LaneEnd
import app.otto.garage.RepairName
import app.otto.garage.SpanKind
import app.otto.garage.shown
import app.otto.model.DoneWhen
import app.otto.model.RepairKind
import kotlin.time.Instant
import kotlinx.datetime.toKotlinLocalDate

@Composable
fun windowLine(car: String, window: HealthWindow): String =
    window.since?.let { stringResource(R.string.health_since, car, window.day(it)) } ?: stringResource(R.string.health_last_months, car)

@Composable
fun headlineText(headline: HealthHeadline, window: HealthWindow): String = when (headline) {
    is HealthHeadline.NoCodesSince -> stringResource(R.string.health_no_codes_since, window.unbroken(headline.since))
    is HealthHeadline.CodesOnSince -> headline.since?.let { pluralStringResource(R.plurals.health_codes_since, headline.count, headline.count, window.unbroken(it)) }
        ?: pluralStringResource(R.plurals.health_codes, headline.count, headline.count)
    HealthHeadline.EngineLightOnly -> stringResource(R.string.health_engine_light)
    HealthHeadline.Incomplete -> stringResource(R.string.health_word_incomplete)
}

@Composable
fun noteText(note: HealthNote, window: HealthWindow): String {
    val day = window.day(note.at)
    return when (note) {
        is HealthNote.AllClear -> stringResource(R.string.health_note_clear, day)
        is HealthNote.StillChecking -> stringResource(R.string.health_note_still_checking, day, note.monitors.complete, note.monitors.supported)
        is HealthNote.NoMonitors -> stringResource(R.string.health_note_no_monitors, day)
        is HealthNote.CodesFound -> stringResource(R.string.health_note_codes, day)
        is HealthNote.EngineLightNoCodes -> stringResource(R.string.health_note_light, day)
        is HealthNote.NotAllRead -> stringResource(R.string.health_note_not_read, day)
        is HealthNote.Cleared -> stringResource(if (note.confirmed) R.string.health_note_cleared else R.string.health_note_not_cleared, day)
    }
}

@Composable
fun endText(end: LaneEnd, window: HealthWindow): String = when (end) {
    LaneEnd.OnNow -> stringResource(R.string.health_on_now)
    is LaneEnd.Fixed -> stringResource(R.string.health_fixed, doneInASentence(end.done))
    is LaneEnd.LastSeen -> stringResource(R.string.health_last_seen, window.day(end.at))
}

@Composable
fun verdictText(verdict: FixVerdict, window: HealthWindow): String = when (verdict) {
    is FixVerdict.StayedAway -> stringResource(R.string.health_stayed_away, codesText(verdict.codes))
    is FixVerdict.CameBack -> stringResource(R.string.health_came_back, codesText(verdict.codes), window.day(verdict.at))
    is FixVerdict.CameBackLater -> stringResource(R.string.health_came_back_later, codesText(verdict.codes), window.day(verdict.at))
    FixVerdict.DriverSaysWorked -> stringResource(R.string.health_you_said_worked)
    FixVerdict.DriverSaysFailed -> stringResource(R.string.health_you_said_failed)
    is FixVerdict.TooSoon -> stringResource(if (verdict.scansCheckIt) R.string.health_too_soon_scans else R.string.health_too_soon)
}

@Composable
fun repairName(name: RepairName): String = when (name) {
    is RepairName.Logged -> workText(name.work)
    is RepairName.Kind -> if (name.kind == RepairKind.Other) stringResource(R.string.health_repair) else name.kind.shown
}

fun tickText(ticks: HealthTicks, tick: HealthTick): String = when (ticks) {
    is HealthTicks.Months -> monthName(tick.date)
    is HealthTicks.Days -> monthAndDay(tick.date)
}

@Composable
fun spokenLane(lane: CodeLane, meaning: String, window: HealthWindow): String {
    val spans = lane.spans.map { spokenSpan(kindName(it), it.span, window) }
    val repairs = lane.repairs.map { stringResource(R.string.health_spoken_day, stringResource(R.string.health_repair), doneInASentence(it.done)) }
    return sentences(listOf("${lane.code.value}, $meaning") + spans + repairs + endText(lane.end, window))
}

@Composable
fun spokenLight(spans: List<HealthSpan>, window: HealthWindow): String =
    sentences(listOf(stringResource(R.string.health_light)) + spans.map { spokenSpan(stringResource(R.string.health_spoken_on), it, window) })

private fun sentences(parts: List<String>): String = parts.joinToString(". ")

@Composable
internal fun kindName(span: CodeSpan): String = stringResource(if (span.kind == SpanKind.Pending) R.string.code_kind_pending else R.string.code_kind_stored)

@Composable
internal fun spokenSpan(kind: String, span: HealthSpan, window: HealthWindow): String {
    val (first, last) = window.day(span.firstSeen) to window.day(span.lastSeen)
    return if (first == last) stringResource(R.string.health_spoken_day, kind, first) else stringResource(R.string.health_spoken_days, kind, first, last)
}

@Composable
internal fun doneInASentence(done: DoneWhen): String = when (done) {
    is DoneWhen.On -> monthAndDay(done.day)
    is DoneWhen.About -> stringResource(R.string.health_about, monthName(done.roughly))
}

internal fun HealthWindow.day(at: Instant): String = if (at < from) dayText(at) else monthAndDay(phoneDate(at).toKotlinLocalDate())

private fun HealthWindow.unbroken(at: Instant): String = day(at).replace(' ', '\u00A0')
