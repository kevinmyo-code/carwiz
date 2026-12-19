package app.otto.voice

import app.otto.model.Miles
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.Units

class SetIntervalTool(private val tools: CarTools, private val log: VoiceLog) {
    private data class Asked(val item: ServiceItem, val interval: ServiceInterval, val turn: Int)

    private var asked: Asked? = null

    suspend fun answer(arguments: Map<String, String>, turn: Int, userSaid: String?): ToolAnswer {
        val units = tools.units()
        val heard = when (val parsed = ServiceArguments.interval(arguments, units)) {
            is HeardInterval.NotUnderstood -> return ToolAnswer.Told("Nothing was changed. ${LogbookWords.notUnderstood(parsed.parts)}")
            is HeardInterval.Change -> parsed
        }
        val was = tools.car().ownSetup?.intervals?.get(heard.item) ?: return ToolAnswer.Told(NOT_SAVED)
        val interval = ServiceInterval.of(heard.every?.miles ?: was.miles, heard.months ?: was.months) ?: return ToolAnswer.Told(outOfRange(units))
        val item = ServiceWords.spoken(heard.item)
        val now = every(interval, heard.every, units)
        if (interval == was) return ToolAnswer.Told("Nothing to change: $item is already due $now.")
        val agreed = asked == Asked(heard.item, interval, turn - 1) && PlainYes.SetServiceInterval.heard(userSaid)
        asked = null
        if (!agreed) return ask(Asked(heard.item, interval, turn), "$item $now, now ${every(was, null, units)}")
        val logged = tools.setInterval(heard.item, interval)
        log.write("set_service_interval outcome=$logged")
        return ToolAnswer.Told(
            when (logged) {
                Logged.Saved -> "Saved: $item is now due $now."
                Logged.NoCar -> NOT_SAVED
            },
        )
    }

    fun interrupted() {
        if (asked == null) return
        asked = null
        log.write("set_service_interval voided")
    }

    private fun ask(ask: Asked, change: String): ToolAnswer {
        asked = ask
        log.write("set_service_interval asked")
        return ToolAnswer.Told(
            "Not saved yet. Read it back and ask \"Change it?\": $change. Call ${OttoTool.SetServiceInterval.toolName} again with " +
                "the same values only if the user says yes on their next turn.",
        )
    }

    private fun every(interval: ServiceInterval, said: SaidDistance?, units: Units): String = listOfNotNull(
        (said ?: interval.miles?.let { distance(it, units) })?.spoken,
        interval.months?.let(ServiceWords::months),
    ).joinToString(" or ", "every ")

    private fun distance(miles: Miles, units: Units) = SaidDistance(units.distance.fromMiles(miles), units.distance)

    private fun outOfRange(units: Units): String = with(ServiceInterval) {
        "Nothing was changed: a service can be due every ${distance(Miles(MILES.first), units).spoken} to " +
            "${distance(Miles(MILES.last), units).spoken}, or every ${MONTHS.first} to ${MONTHS.last} months. Tell the user."
    }

    private companion object {
        const val NOT_SAVED = "Not saved: service intervals belong to a car in the user's garage, and this call is not about one."
    }
}
