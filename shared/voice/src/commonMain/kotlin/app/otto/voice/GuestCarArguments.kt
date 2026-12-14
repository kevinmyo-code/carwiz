package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Units
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal sealed interface HeardGuest {
    data class Car(val guest: GuestCar, val notUnderstood: List<String>) : HeardGuest

    data class NoReason(val said: String?) : HeardGuest
}

internal object GuestCarArguments {
    private const val REASON = "reason"
    private val reasons = GuestReason.toldByUser.mapNotNull { it.wire }

    fun parameters(units: Units): List<ToolParameter> = CarDetailsArguments.vehicleParameters(units) +
        ToolParameter(REASON, ParameterType.OneOf(reasons), "Why: " + GuestReason.toldByUser.joinToString { "${it.wire} for ${it.said}" } + ".")

    fun heard(arguments: Map<String, String>, before: GuestCar?, now: Instant, zone: TimeZone): HeardGuest {
        val said = arguments[REASON]
        val reason = said?.let(GuestReason::named) ?: return HeardGuest.NoReason(said)
        val heard = CarDetailsArguments.vehicle(arguments, now, zone)
        val details = before?.details?.takeIf { heard.details.sameCarAs(it) }?.let(heard.details::orElse) ?: heard.details
        return HeardGuest.Car(GuestCar(details, reason), heard.notUnderstood)
    }

    fun noReason(said: String?): String =
        "Not switched: send $REASON as ${reasons.joinToString(" or ")}" + said?.let { ", not \"$it\"" }.orEmpty() + "."

    private fun CarDetails.sameCarAs(before: CarDetails): Boolean =
        make.sameOrUnsaid(before.make) && model.sameOrUnsaid(before.model)

    private fun String?.sameOrUnsaid(before: String?): Boolean = this == null || equals(before, ignoreCase = true)
}
