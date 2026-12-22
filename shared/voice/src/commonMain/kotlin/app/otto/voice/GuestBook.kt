package app.otto.voice

data class NextGuest(val car: GuestCar, val sameCar: Boolean)

interface GuestBook {
    val guest: GuestCar

    fun change(edit: (GuestCar) -> NextGuest): NextGuest
}

class HeldGuest(start: GuestCar = GuestCar.NoDetails) : GuestBook {
    override var guest: GuestCar = start
        private set

    override fun change(edit: (GuestCar) -> NextGuest): NextGuest = edit(guest).also { guest = it.car }
}
