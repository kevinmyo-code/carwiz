package app.otto.voice

import app.otto.model.CarDetails

sealed interface CallCar {
    data object Garage : CallCar

    data class Guest(val car: GuestCar) : CallCar
}

data class GuestCar(val details: CarDetails, val reason: GuestReason, val scan: GuestScan? = null) {
    val spoken: String? get() = listOfNotNull(details.year?.toString(), details.make, details.model).joinToString(" ").ifEmpty { null }

    fun scanned(scan: GuestScan): GuestCar = copy(details = scan.decoded?.orElse(details) ?: details, scan = scan)

    companion object {
        val NoDetails = GuestCar(CarDetails.None, GuestReason.Other)
    }
}

enum class GuestReason(val wire: String, val said: String, val checklist: GuestChecklist) {
    Friend("friend", "a friend's car", GuestChecklist.None),
    Buying("buying", "a car the user may buy", GuestChecklist.PrePurchase),
    Other("other", "another car", GuestChecklist.None),
    ;

    companion object {
        fun named(wire: String): GuestReason? = entries.firstOrNull { it.wire == wire.trim().lowercase() }
    }
}
