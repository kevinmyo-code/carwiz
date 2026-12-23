package app.otto.voice

sealed interface GuestOdometer {
    data class Kilometres(val value: Double) : GuestOdometer

    data object NotReported : GuestOdometer

    data class NotRead(val reason: String) : GuestOdometer
}
