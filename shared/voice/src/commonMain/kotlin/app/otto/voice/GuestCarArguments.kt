package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.model.VinText
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal sealed interface HeardGuest {
    data class Car(val said: CarDetails, val reason: GuestReason, val vin: VinText, val notUnderstood: List<String>) : HeardGuest

    data class UnknownReason(val said: String) : HeardGuest
}

internal object GuestCarArguments {
    private const val REASON = "reason"
    const val VIN = "vin"
    private val reasons = GuestReason.entries.map { it.wire }

    fun parameters(units: Units): List<ToolParameter> = CarDetailsArguments.vehicleParameters(units) +
        ToolParameter(
            REASON,
            ParameterType.OneOf(reasons),
            "Why: " + GuestReason.entries.joinToString { "${it.wire} for ${it.said}" } + ". Leave it out to keep the reason already given.",
            required = false,
        ) +
        ToolParameter(VIN, ParameterType.Text, "The car's 17-character VIN, when the user gives or corrects it.", required = false)

    fun heard(arguments: Map<String, String>, before: GuestCar?, now: Instant, zone: TimeZone): HeardGuest {
        val said = arguments[REASON]
        val reason = if (said == null) before?.reason ?: GuestReason.Other else GuestReason.named(said) ?: return HeardGuest.UnknownReason(said)
        val heard = CarDetailsArguments.vehicle(arguments, now, zone)
        return HeardGuest.Car(heard.details, reason, VinText.read(arguments[VIN].orEmpty()), heard.notUnderstood)
    }

    fun unknownReason(said: String): String =
        "Not switched: send $REASON as ${reasons.dropLast(1).joinToString()}, or ${reasons.last()}, not \"$said\"."
}
