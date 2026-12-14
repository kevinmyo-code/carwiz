package app.otto.voice

import app.otto.model.CarDetails

sealed interface CallCar {
    data object Garage : CallCar

    data class Guest(val car: GuestCar) : CallCar
}

data class GuestCar(val details: CarDetails, val reason: GuestReason) {
    val spoken: String? get() = listOfNotNull(details.year?.toString(), details.make, details.model).joinToString(" ").ifEmpty { null }

    companion object {
        val Unknown = GuestCar(CarDetails.None, GuestReason.Unsaid)
    }
}

enum class GuestReason(val wire: String?, val said: String) {
    Friend("friend", "a friend's car"),
    Buying("buying", "a car the user may buy"),
    Unsaid(null, "another car"),
    ;

    companion object {
        val toldByUser: List<GuestReason> = entries.filter { it.wire != null }

        fun named(wire: String): GuestReason? = toldByUser.firstOrNull { it.wire == wire.trim().lowercase() }
    }
}
