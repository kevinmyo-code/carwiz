package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.OdometerCheck
import app.otto.model.Units
import app.otto.model.checkOdometer
import kotlinx.datetime.TimeZone

internal object EntryDoubt {
    suspend fun ofMileage(said: SaidDistance?, done: DoneWhen, details: CarDetailsBook, units: Units, zone: TimeZone): String? {
        if (said == null) return null
        return when (val check = checkOdometer(said.miles, details.lastOdometer(), done.roughly)) {
            OdometerCheck.Plausible, is OdometerCheck.FarBelowLast -> null
            OdometerCheck.FirstReadingTooHigh -> "${said.told} is more than a car's odometer is likely to show"
            is OdometerCheck.TooFarAboveLast ->
                "${said.told} is more than the car could show, since the odometer read ${spokenReading(check.last, units, zone)}"
        }
    }

    fun held(doubt: String, entry: String): ToolAnswer = ToolAnswer.Told(
        "Not saved yet: $doubt. Read the entry back to the user: $entry. Ask whether it is right. " +
            "If they confirm it, send it again with ${ServiceArguments.CONFIRMED} true.",
    )
}
