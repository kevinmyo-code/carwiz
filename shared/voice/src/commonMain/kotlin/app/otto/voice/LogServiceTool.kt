package app.otto.voice

import app.otto.model.EntrySource
import app.otto.model.OdometerCheck
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.model.checkOdometer
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal object LogServiceTool {
    private const val SURE_YEARS = 5
    private val SURE_SPAN = (SURE_YEARS * 365.25).days

    suspend fun log(
        arguments: Map<String, String>,
        book: MaintenanceBook,
        details: CarDetailsBook,
        open: List<CallDiagnosis>,
        units: Units,
        now: Instant,
        zone: TimeZone,
    ): ToolAnswer =
        when (val heard = ServiceArguments.heard(arguments, units, now, zone)) {
            is HeardService.NotUnderstood -> ToolAnswer.Told(heard.parts.joinToString("; ", "Nothing was saved. Not understood: ", "."))
            HeardService.NoTime -> ToolAnswer.Told(
                with(ServiceArguments) {
                    "Nothing was saved: no time was sent. If the user said when, such as today or last month, send it again with " +
                        "$DONE_ON or $MONTHS_AGO, which is 0 for this month. Ask the user only if they did not say. Send $NOT_KNOWN true if they do not know."
                },
            )
            is HeardService.NotKnown -> saved(book.notKnown(heard.item), CleanSave.ServiceSkipped(heard.item)) {
                "Noted that the user does not know or skipped the ${ServiceWords.spoken(heard.item)}. Do not ask about it again in this call."
            }
            is HeardService.Done -> done(heard, book, details, open, units, now, zone)
        }

    private suspend fun done(
        heard: HeardService.Done,
        book: MaintenanceBook,
        details: CarDetailsBook,
        open: List<CallDiagnosis>,
        units: Units,
        now: Instant,
        zone: TimeZone,
    ): ToolAnswer {
        val words = ServiceWords.toldNow(heard.work, heard.done, heard.mileage?.told, heard.details)
        val doubt = if (heard.confirmed) null else dateDoubt(heard, now) ?: mileageDoubt(heard, details, units, zone)
        if (doubt != null) {
            return ToolAnswer.Told(
                "Not saved yet: $doubt. Read the entry back to the user: $words. Ask whether it is right. " +
                    "If they confirm it, send it again with ${ServiceArguments.CONFIRMED} true.",
            )
        }
        val entry = ServiceEntry(heard.work, heard.done, heard.mileage?.miles, EntrySource.Call, heard.details)
        val ask = LinkFixTool.asked(open).takeIf { heard.work is ServiceWork.Described }
        val logged = book.log(entry)
        if (ask != null && logged == Logged.Saved) return ToolAnswer.Told("Saved to the maintenance log: $words. $ask")
        return saved(logged, CleanSave.ServiceLogged(heard.work, heard.done, heard.mileage, CalendarDay.onPhone(now, zone), heard.details)) { "Saved to the maintenance log: $words." }
    }

    private fun dateDoubt(heard: HeardService.Done, now: Instant): String? =
        "it was done ${ServiceWords.toldNow(heard.done)}, more than $SURE_YEARS years ago".takeIf { now - heard.done.roughly > SURE_SPAN }

    private suspend fun mileageDoubt(heard: HeardService.Done, details: CarDetailsBook, units: Units, zone: TimeZone): String? {
        val said = heard.mileage ?: return null
        return when (val check = checkOdometer(said.miles, details.lastOdometer(), heard.done.roughly)) {
            OdometerCheck.Plausible, is OdometerCheck.FarBelowLast -> null
            OdometerCheck.FirstReadingTooHigh -> "${said.told} is more than a car's odometer is likely to show"
            is OdometerCheck.TooFarAboveLast ->
                "${said.told} is more than the car could show, since the odometer read ${spokenReading(check.last, units, zone)}"
        }
    }

    private inline fun saved(logged: Logged, save: CleanSave, told: () -> String): ToolAnswer = when (logged) {
        Logged.Saved -> ToolAnswer.Saved(told(), save)
        Logged.NoCar -> ToolAnswer.Told("Not saved: the user has no car in the garage yet. Save the car's details first.")
    }
}
