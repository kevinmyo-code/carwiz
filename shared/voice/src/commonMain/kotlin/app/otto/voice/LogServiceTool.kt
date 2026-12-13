package app.otto.voice

import app.otto.model.EntrySource
import app.otto.model.OdometerCheck
import app.otto.model.ServiceEntry
import app.otto.model.Units
import app.otto.model.checkOdometer
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

internal object LogServiceTool {
    private const val SURE_YEARS = 5
    private val SURE_SPAN = (SURE_YEARS * 365.25).days

    suspend fun log(arguments: Map<String, String>, book: MaintenanceBook, details: CarDetailsBook, units: Units, now: Instant): String =
        when (val heard = ServiceArguments.heard(arguments, units, now)) {
            is HeardService.NotUnderstood -> heard.parts.joinToString("; ", "Nothing was saved. Not understood: ", ".")
            HeardService.NoTime -> with(ServiceArguments) { "Nothing was saved. Send $DONE_ON or $MONTHS_AGO, or $NOT_KNOWN true if the user does not know." }
            is HeardService.NotKnown -> saved(book.notKnown(heard.item)) {
                "Noted that the user does not know or skipped the ${ServiceWords.spoken(heard.item)}. Do not ask about it again in this call."
            }
            is HeardService.Done -> done(heard, book, details, units, now)
        }

    private suspend fun done(heard: HeardService.Done, book: MaintenanceBook, details: CarDetailsBook, units: Units, now: Instant): String {
        val words = ServiceWords.toldNow(heard.item, heard.done, heard.saidMileage)
        val doubt = if (heard.confirmed) null else dateDoubt(heard, now) ?: mileageDoubt(heard, details, units, now)
        if (doubt != null) {
            return "Not saved yet: $doubt. Read the entry back to the user: $words. Ask whether it is right. " +
                "If they confirm it, send it again with ${ServiceArguments.CONFIRMED} true."
        }
        val entry = ServiceEntry(heard.item, heard.done, heard.mileage, EntrySource.Call)
        return saved(book.log(entry)) { "Saved to the maintenance log: $words." }
    }

    private fun dateDoubt(heard: HeardService.Done, now: Instant): String? =
        "it was done ${ServiceWords.toldNow(heard.done)}, more than $SURE_YEARS years ago".takeIf { now - heard.done.roughly > SURE_SPAN }

    private suspend fun mileageDoubt(heard: HeardService.Done, details: CarDetailsBook, units: Units, now: Instant): String? {
        val miles = heard.mileage ?: return null
        return when (val check = checkOdometer(miles, details.lastOdometer(), now)) {
            OdometerCheck.Plausible, is OdometerCheck.FarBelowLast -> null
            OdometerCheck.FirstReadingTooHigh -> "${heard.saidMileage} is more than a car's odometer is likely to show"
            is OdometerCheck.TooFarAboveLast ->
                "${heard.saidMileage} is more than the car could show, since the odometer read ${spokenReading(check.last, units)}"
        }
    }

    private inline fun saved(logged: Logged, said: () -> String): String = when (logged) {
        Logged.Saved -> said()
        Logged.NoCar -> "Not saved: the user has no car in the garage yet. Save the car's details first."
    }
}
