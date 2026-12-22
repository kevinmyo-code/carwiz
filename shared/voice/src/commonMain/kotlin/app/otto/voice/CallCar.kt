package app.otto.voice

sealed interface CallCar {
    data object Garage : CallCar

    data class Guest(val car: GuestCar) : CallCar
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
