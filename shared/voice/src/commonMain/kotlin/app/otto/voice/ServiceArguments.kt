package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

internal sealed interface HeardService {
    data class Done(val work: ServiceWork, val done: DoneWhen, val mileage: SaidDistance?, val confirmed: Boolean) : HeardService

    data class NotKnown(val item: ServiceItem) : HeardService

    data object NoTime : HeardService

    data class NotUnderstood(val parts: List<String>) : HeardService
}

internal object ServiceArguments {
    private const val ITEM = "item"
    private const val OTHER = "other"
    private const val WORK = "work"
    const val DONE_ON = "done_on"
    const val MONTHS_AGO = "months_ago"
    private const val MILEAGE_PREFIX = "mileage_"
    const val NOT_KNOWN = "not_known"
    const val CONFIRMED = "confirmed"
    private val MONTHS = 0..240
    private val items = ServiceWords.arguments + OTHER
    val logged: Map<String, (String) -> String?> = mapOf(
        ITEM to { value -> value.takeIf { it in items } },
        NOT_KNOWN to ::yesNoLogged,
        CONFIRMED to ::yesNoLogged,
    )
    private val DAY = Regex("""\d{4}-\d{2}-\d{2}""")

    private fun mileage(units: Units) = MILEAGE_PREFIX + units.distance.spoken

    fun parameters(units: Units) = listOf(
        ToolParameter(ITEM, ParameterType.OneOf(items), "The service the user told you about, or $OTHER for any other work."),
        ToolParameter(WORK, ParameterType.Text, "What was done, in a few words, such as replaced the serpentine belt. Send it when $ITEM is $OTHER.", required = false),
        ToolParameter(DONE_ON, ParameterType.Text, "The day the work was done, as YYYY-MM-DD, when the user gave a date.", required = false),
        ToolParameter(MONTHS_AGO, ParameterType.Integer, "About how many months ago the work was done, when the user gave no date. Send 0 for this month.", required = false),
        ToolParameter(mileage(units), ParameterType.Integer, "What the odometer showed when the work was done, in ${units.distance.spoken}, if the user knows.", required = false),
        ToolParameter(NOT_KNOWN, ParameterType.YesNo, "True when the user does not know when it was last done, or wants to skip it.", required = false),
        ToolParameter(CONFIRMED, ParameterType.YesNo, "True only when this tool asked you to read the entry back and the user said it is right.", required = false),
    )

    fun heard(arguments: Map<String, String>, units: Units, now: Instant, zone: TimeZone): HeardService {
        val given = arguments.mapValues { it.value.trim() }.filterValues { it.isNotEmpty() }
        val notUnderstood = mutableListOf<String>()
        fun <T> read(name: String, hint: String, parse: (String) -> T?): T? = given[name]?.let { text ->
            parse(text) ?: null.also { notUnderstood += "$name \"$text\" ($hint)" }
        }
        val itemHint = "send one of ${items.joinToString()}"
        val work = if (given[ITEM].equals(OTHER, ignoreCase = true)) {
            read(WORK, "send at most ${ServiceWork.Described.MOST_CHARS} characters", ServiceWork.Described::of)
                .also { if (WORK !in given) notUnderstood += "no $WORK (send what was done in a few words when $ITEM is $OTHER)" }
        } else {
            read(ITEM, itemHint, ServiceWords::itemArgued)?.let(ServiceWork::Listed)
        }
        if (ITEM !in given) notUnderstood += "no $ITEM ($itemHint)"
        val notKnown = read(NOT_KNOWN, "send true or false") { it.toBooleanStrictOrNull() } ?: false
        val day = read(DONE_ON, "send a past date as YYYY-MM-DD") { text -> dayOf(text)?.takeIf { it <= CalendarDay.onPhone(now, zone) } }
        val months = read(MONTHS_AGO, "send ${MONTHS.first} to ${MONTHS.last}") { text -> wholeNumber(text)?.takeIf { it in MONTHS } }
        val said = read(mileage(units), "send a whole number of ${units.distance.spoken}") { text -> wholeNumber(text)?.takeIf { it >= 0 } }
        val confirmed = read(CONFIRMED, "send true or false") { it.toBooleanStrictOrNull() } ?: false
        if (notUnderstood.isNotEmpty() || work == null) return HeardService.NotUnderstood(notUnderstood)
        val done = day?.let { DoneWhen.On(it) } ?: months?.let { DoneWhen.About(it, now) }
            ?: return notTimed(work, notKnown)
        return HeardService.Done(work, done, said?.let { SaidDistance(it, units.distance) }, confirmed)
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
