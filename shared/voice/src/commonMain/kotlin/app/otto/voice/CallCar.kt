package app.otto.voice

import app.otto.model.CarDetails

sealed interface CallCar {
    data object Garage : CallCar

    data class Guest(val car: GuestCar) : CallCar
}

data class GuestCar(val details: CarDetails, val reason: GuestReason, val scan: GuestScan? = null) {
    val spoken: String? get() = listOfNotNull(details.year?.toString(), details.make, details.model).joinToString(" ").ifEmpty { null }

    fun scanned(scan: GuestScan): GuestCar = copy(details = scan.decoded?.orElse(details) ?: details, scan = scan)
}

enum class GuestReason(val wire: String, val said: String) {
    Friend("friend", "a friend's car"),
    Buying("buying", "a car the user may buy"),
    Other("other", "another car"),
    ;

    companion object {
        fun named(wire: String): GuestReason? = entries.firstOrNull { it.wire == wire.trim().lowercase() }
    }
}
