package app.otto.voice

enum class CarPick { OwnCar, AnotherCar }

interface CarChoice {
    fun current(): CarPick

    suspend fun choose(pick: CarPick)
}

class HeldCarChoice(private var pick: CarPick) : CarChoice {
    override fun current(): CarPick = pick

    override suspend fun choose(pick: CarPick) {
        this.pick = pick
    }
}

val CallCar.pick: CarPick
    get() = when (this) {
        CallCar.Garage -> CarPick.OwnCar
        is CallCar.Guest -> CarPick.AnotherCar
    }
