package app.otto.voice

import app.otto.model.DoneBy
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.EntryNote
import app.otto.model.Money
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

internal sealed interface HeardService {
    data class Done(val work: ServiceWork, val done: DoneWhen, val mileage: SaidDistance?, val details: EntryDetails, val confirmed: Boolean) : HeardService

    data class NotKnown(val item: ServiceItem) : HeardService

    data object NoTime : HeardService

    data class NotUnderstood(val parts: List<String>) : HeardService
}

internal sealed interface HeardEdit {
    data class Change(
        val number: Int,
        val work: ServiceWork?,
        val done: DoneWhen?,
        val mileage: SaidDistance?,
        val details: EntryDetails,
        val confirmed: Boolean,
    ) : HeardEdit

    data class NotUnderstood(val parts: List<String>) : HeardEdit
}

internal sealed interface HeardInterval {
    data class Change(val item: ServiceItem, val every: SaidDistance?, val months: Int?) : HeardInterval

    data class NotUnderstood(val parts: List<String>) : HeardInterval
}

internal sealed interface HeardEntry {
    data class Number(val number: Int) : HeardEntry

    data class NotUnderstood(val parts: List<String>) : HeardEntry
}

internal object ServiceArguments {
    private const val ITEM = "item"
    private const val OTHER = "other"
    private const val WORK = "work"
    const val DONE_ON = "done_on"
    const val MONTHS_AGO = "months_ago"
    private const val MILEAGE_PREFIX = "mileage_"
    private const val COST = "cost"
    private const val DONE_BY = "done_by"
    private const val NOTE = "note"
    const val NOT_KNOWN = "not_known"
    const val CONFIRMED = "confirmed"
    private const val ENTRY = "entry"
    private const val EVERY_PREFIX = "every_"
    private const val EVERY_MONTHS = "every_months"
    private val MONTHS = 0..240
    private val items = ServiceWords.arguments + OTHER
    val logged: Map<String, (String) -> String?> = mapOf(
        ITEM to { value -> value.takeIf { it in items } },
        NOT_KNOWN to ::yesNoLogged,
        CONFIRMED to ::yesNoLogged,
    )
    private val DAY = Regex("""\d{4}-\d{2}-\d{2}""")

    private fun mileage(units: Units) = MILEAGE_PREFIX + units.distance.spoken

    private fun every(units: Units) = EVERY_PREFIX + units.distance.spoken

    fun parameters(units: Units) = listOf(
        ToolParameter(ITEM, ParameterType.OneOf(items), "The service the user told you about, or $OTHER for any other work."),
        ToolParameter(WORK, ParameterType.Text, "What was done, in a few words, such as replaced the serpentine belt. Send it when $ITEM is $OTHER.", required = false),
        ToolParameter(DONE_ON, ParameterType.Text, "The day the work was done, as YYYY-MM-DD, when the user gave a date.", required = false),
        ToolParameter(MONTHS_AGO, ParameterType.Integer, "About how many months ago the work was done, when the user gave no date. Send 0 for this month.", required = false),
        ToolParameter(mileage(units), ParameterType.Integer, "What the odometer showed when the work was done, in ${units.distance.spoken}, if the user knows.", required = false),
        *detailParameters("if the user said"),
        ToolParameter(NOT_KNOWN, ParameterType.YesNo, "True when the user does not know when it was last done, or wants to skip it.", required = false),
        confirmedParameter(),
    )

    fun editParameters(units: Units) = listOf(
        entryParameter("change"),
        ToolParameter(ITEM, ParameterType.OneOf(items), "The service that was done, only when the user corrects it, or $OTHER for any other work.", required = false),
        ToolParameter(WORK, ParameterType.Text, "What was done, in a few words. Send it when $ITEM is $OTHER.", required = false),
        ToolParameter(DONE_ON, ParameterType.Text, "The day the work was done, as YYYY-MM-DD, only when the user corrects the date.", required = false),
        ToolParameter(MONTHS_AGO, ParameterType.Integer, "About how many months ago the work was done, when the user corrects the time but gives no date.", required = false),
        ToolParameter(mileage(units), ParameterType.Integer, "What the odometer showed, in ${units.distance.spoken}, only when the user corrects the mileage.", required = false),
        *detailParameters("only when the user adds or corrects it"),
        confirmedParameter(),
    )

    private fun confirmedParameter() =
        ToolParameter(CONFIRMED, ParameterType.YesNo, "True only when this tool asked you to read the entry back and the user said it is right.", required = false)

    private fun detailParameters(whenToSend: String) = arrayOf(
        ToolParameter(COST, ParameterType.Number, "What it cost, as a plain number such as 89.50, $whenToSend.", required = false),
        ToolParameter(DONE_BY, ParameterType.Text, "Who did the work, such as a shop's name, $whenToSend.", required = false),
        ToolParameter(NOTE, ParameterType.Text, "A short note to keep with the entry, $whenToSend.", required = false),
    )

    fun intervalParameters(units: Units) = listOf(
        ToolParameter(ITEM, ParameterType.OneOf(ServiceWords.arguments), "The service whose interval the user wants to change."),
        ToolParameter(every(units), ParameterType.Integer, "How many ${units.distance.spoken} apart it should be done, if the user said.", required = false),
        ToolParameter(EVERY_MONTHS, ParameterType.Integer, "How many months apart it should be done, if the user said.", required = false),
    )

    fun entryParameter(verb: String) =
        ToolParameter(ENTRY, ParameterType.Integer, "The number of the entry to $verb, from the maintenance log in the car facts.")

    fun heard(arguments: Map<String, String>, units: Units, now: Instant, zone: TimeZone): HeardService {
        val given = Given(arguments)
        val work = given.work()
        if (ITEM !in given) given.notUnderstood += "no $ITEM (${itemHint()})"
        val notKnown = given.read(NOT_KNOWN, "send true or false") { it.toBooleanStrictOrNull() } ?: false
        val done = given.done(now, zone)
        val said = given.distance(units)
        val details = given.details()
        val confirmed = given.confirmed()
        if (given.notUnderstood.isNotEmpty() || work == null) return HeardService.NotUnderstood(given.notUnderstood)
        return done?.let { HeardService.Done(work, it, said, details, confirmed) } ?: notTimed(work, notKnown)
    }

    fun edited(arguments: Map<String, String>, units: Units, now: Instant, zone: TimeZone): HeardEdit {
        val given = Given(arguments)
        val number = given.entry()
        val work = given.work()
        if (WORK in given && ITEM !in given) given.notUnderstood += "$WORK with no $ITEM (send $ITEM $OTHER with it)"
        val done = given.done(now, zone)
        val said = given.distance(units)
        val details = given.details()
        val confirmed = given.confirmed()
        if (given.notUnderstood.isNotEmpty() || number == null) return HeardEdit.NotUnderstood(given.notUnderstood)
        if (work == null && done == null && said == null && details == EntryDetails()) {
            return HeardEdit.NotUnderstood(listOf("nothing to change (send $ITEM, $DONE_ON, $MONTHS_AGO, ${mileage(units)}, $COST, $DONE_BY, or $NOTE)"))
        }
        return HeardEdit.Change(number, work, done, said, details, confirmed)
    }

    fun interval(arguments: Map<String, String>, units: Units): HeardInterval {
        val given = Given(arguments)
        val hint = "send one of ${ServiceWords.arguments.joinToString()}"
        if (ITEM !in given) given.notUnderstood += "no $ITEM ($hint)"
        val item = given.read(ITEM, hint, ServiceWords::itemArgued)
        val every = given.read(every(units), "send a whole number of ${units.distance.spoken}", ::wholeNumber)?.let { SaidDistance(it, units.distance) }
        val months = given.read(EVERY_MONTHS, "send a whole number of months", ::wholeNumber)
        if (every(units) !in given && EVERY_MONTHS !in given) given.notUnderstood += "nothing to change (send ${every(units)}, $EVERY_MONTHS, or both)"
        if (given.notUnderstood.isNotEmpty() || item == null) return HeardInterval.NotUnderstood(given.notUnderstood)
        return HeardInterval.Change(item, every, months)
    }

    fun entry(arguments: Map<String, String>): HeardEntry {
        val given = Given(arguments)
        return given.entry()?.let(HeardEntry::Number) ?: HeardEntry.NotUnderstood(given.notUnderstood)
    }

    private class Given(arguments: Map<String, String>) {
        val values = arguments.mapValues { it.value.trim() }.filterValues { it.isNotEmpty() }
        val notUnderstood = mutableListOf<String>()

        operator fun contains(name: String): Boolean = name in values

        fun <T> read(name: String, hint: String, parse: (String) -> T?): T? = values[name]?.let { text ->
            parse(text) ?: null.also { notUnderstood += "$name \"$text\" ($hint)" }
        }
    }

    private fun Given.confirmed(): Boolean = read(CONFIRMED, "send true or false") { it.toBooleanStrictOrNull() } ?: false

    private fun itemHint() = "send one of ${items.joinToString()}"

    private fun Given.work(): ServiceWork? = if (values[ITEM].equals(OTHER, ignoreCase = true)) {
        read(WORK, "send at most ${ServiceWork.Described.MOST_CHARS} characters", ServiceWork.Described::of)
            .also { if (WORK !in this) notUnderstood += "no $WORK (send what was done in a few words when $ITEM is $OTHER)" }
    } else {
        read(ITEM, itemHint(), ServiceWords::itemArgued)?.let(ServiceWork::Listed)
    }

    private fun Given.done(now: Instant, zone: TimeZone): DoneWhen? {
        val day = read(DONE_ON, "send a past date as YYYY-MM-DD") { text -> dayOf(text)?.takeIf { it <= CalendarDay.onPhone(now, zone) } }
        val months = read(MONTHS_AGO, "send ${MONTHS.first} to ${MONTHS.last}") { text -> wholeNumber(text)?.takeIf { it in MONTHS } }
        return day?.let { DoneWhen.On(it) } ?: months?.let { DoneWhen.About(it, now) }
    }

    private fun Given.distance(units: Units): SaidDistance? =
        read(mileage(units), "send a whole number of ${units.distance.spoken}") { text -> wholeNumber(text)?.takeIf { it >= 0 } }
            ?.let { SaidDistance(it, units.distance) }

    private fun Given.details() = EntryDetails(
        cost = read(COST, "send a plain number, such as 89.50", Money::typed),
        doneBy = read(DONE_BY, "send at most ${DoneBy.MOST_CHARS} characters", DoneBy::of),
        note = read(NOTE, "send at most ${EntryNote.MOST_CHARS} characters", EntryNote::of),
    )

    private fun Given.entry(): Int? {
        val hint = "send the entry's number from the maintenance log in the car facts"
        if (ENTRY !in this) notUnderstood += "no $ENTRY ($hint)"
        return read(ENTRY, hint) { text -> wholeNumber(text)?.takeIf { it >= 1 } }
    }

    private fun notTimed(work: ServiceWork, notKnown: Boolean): HeardService = when {
        !notKnown -> HeardService.NoTime
        work is ServiceWork.Listed -> HeardService.NotKnown(work.item)
        else -> HeardService.NotUnderstood(listOf("$NOT_KNOWN true with $ITEM $OTHER (save nothing when the user does not know when other work was done)"))
    }

    private fun dayOf(text: String): LocalDate? =
        if (DAY.matches(text)) runCatching { LocalDate.parse(text) }.getOrNull() else null

    private fun wholeNumber(text: String): Int? = text.toDoubleOrNull()?.takeIf { it % 1.0 == 0.0 && it <= Int.MAX_VALUE }?.toInt()
}
