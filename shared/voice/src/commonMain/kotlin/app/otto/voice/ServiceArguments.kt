package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.ServiceItem
import app.otto.model.Units
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

internal sealed interface HeardService {
    data class Done(val item: ServiceItem, val done: DoneWhen, val mileage: SaidDistance?, val confirmed: Boolean) : HeardService

    data class NotKnown(val item: ServiceItem) : HeardService

    data object NoTime : HeardService

    data class NotUnderstood(val parts: List<String>) : HeardService
}

internal object ServiceArguments {
    private const val ITEM = "item"
    const val DONE_ON = "done_on"
    const val MONTHS_AGO = "months_ago"
    private const val MILEAGE_PREFIX = "mileage_"
    const val NOT_KNOWN = "not_known"
    const val CONFIRMED = "confirmed"
    private val MONTHS = 0..240
    val logged: Map<String, (String) -> String?> = mapOf(
        ITEM to { value -> value.takeIf { it in ServiceWords.arguments } },
        NOT_KNOWN to ::yesNoLogged,
        CONFIRMED to ::yesNoLogged,
    )
    private val DAY = Regex("""\d{4}-\d{2}-\d{2}""")

    private fun mileage(units: Units) = MILEAGE_PREFIX + units.distance.spoken

    fun parameters(units: Units) = listOf(
        ToolParameter(ITEM, ParameterType.OneOf(ServiceWords.arguments), "The service the user told you about."),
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
        val item = read(ITEM, "send one of ${ServiceWords.arguments.joinToString()}", ServiceWords::itemArgued)
        if (item == null && ITEM !in given) notUnderstood += "no $ITEM (send one of ${ServiceWords.arguments.joinToString()})"
        val notKnown = read(NOT_KNOWN, "send true or false") { it.toBooleanStrictOrNull() } ?: false
        val day = read(DONE_ON, "send a past date as YYYY-MM-DD") { text -> dayOf(text)?.takeIf { it <= CalendarDay.onPhone(now, zone) } }
        val months = read(MONTHS_AGO, "send ${MONTHS.first} to ${MONTHS.last}") { text -> wholeNumber(text)?.takeIf { it in MONTHS } }
        val said = read(mileage(units), "send a whole number of ${units.distance.spoken}") { text -> wholeNumber(text)?.takeIf { it >= 0 } }
        val confirmed = read(CONFIRMED, "send true or false") { it.toBooleanStrictOrNull() } ?: false
        if (notUnderstood.isNotEmpty() || item == null) return HeardService.NotUnderstood(notUnderstood)
        val done = day?.let { DoneWhen.On(it) } ?: months?.let { DoneWhen.About(it, now) }
            ?: return if (notKnown) HeardService.NotKnown(item) else HeardService.NoTime
        return HeardService.Done(item, done, said?.let { SaidDistance(it, units.distance) }, confirmed)
    }

    private fun dayOf(text: String): LocalDate? =
        if (DAY.matches(text)) runCatching { LocalDate.parse(text) }.getOrNull() else null

    private fun wholeNumber(text: String): Int? = text.toDoubleOrNull()?.takeIf { it % 1.0 == 0.0 && it <= Int.MAX_VALUE }?.toInt()
}
