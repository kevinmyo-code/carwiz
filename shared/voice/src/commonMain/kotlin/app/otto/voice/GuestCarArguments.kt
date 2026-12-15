package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Units
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal sealed interface HeardGuest {
    data class Car(val guest: GuestCar, val notUnderstood: List<String>) : HeardGuest

    data class UnknownReason(val said: String) : HeardGuest
}

internal object GuestCarArguments {
    private const val REASON = "reason"
    private val reasons = GuestReason.entries.map { it.wire }

    fun parameters(units: Units): List<ToolParameter> = CarDetailsArguments.vehicleParameters(units) +
        ToolParameter(
            REASON,
            ParameterType.OneOf(reasons),
            "Why: " + GuestReason.entries.joinToString { "${it.wire} for ${it.said}" } + ". Leave it out to keep the reason already given.",
            required = false,
        )

    fun heard(arguments: Map<String, String>, before: GuestCar?, now: Instant, zone: TimeZone): HeardGuest {
        val said = arguments[REASON]
        val reason = if (said == null) before?.reason ?: GuestReason.Other else GuestReason.named(said) ?: return HeardGuest.UnknownReason(said)
        val heard = CarDetailsArguments.vehicle(arguments, now, zone)
        val same = before?.takeIf { heard.details.sameCarAs(it.details) }
        return HeardGuest.Car(GuestCar(same?.details?.let(heard.details::orElse) ?: heard.details, reason, same?.scan), heard.notUnderstood)
    }

    fun unknownReason(said: String): String =
        "Not switched: send $REASON as ${reasons.dropLast(1).joinToString()}, or ${reasons.last()}, not \"$said\"."

    fun sameCar(heard: CarDetails, before: CarDetails): Boolean = heard.sameCarAs(before)

    private fun CarDetails.sameCarAs(before: CarDetails): Boolean =
        make.sameOrUnsaid(before.make) && model.sameOrUnsaid(before.model)

    private fun String?.sameOrUnsaid(before: String?): Boolean = this == null || equals(before, ignoreCase = true)
}
