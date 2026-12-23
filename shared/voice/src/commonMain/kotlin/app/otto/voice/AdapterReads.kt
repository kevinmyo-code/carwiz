package app.otto.voice

sealed interface AdapterReads {
    data object ThisCar : AdapterReads

    data object NoVin : AdapterReads

    data object NotReadYet : AdapterReads

    data object NewCar : AdapterReads

    sealed interface AnotherCar : AdapterReads {
        val where: String
    }

    data class GarageCar(val name: String) : AnotherCar {
        override val where: String get() = "plugged into another car from the garage, the $name"
    }

    data object GuestCar : AnotherCar {
        override val where = "still plugged into the guest car"
    }

    data object UnknownCar : AnotherCar {
        override val where = "plugged into another car, which is not in the garage"
    }
}

val AdapterReads.whyNotThisCar: String?
    get() = when (this) {
        AdapterReads.ThisCar, AdapterReads.NoVin, AdapterReads.NewCar -> null
        AdapterReads.NotReadYet -> "the app has not read yet which car the adapter is plugged into"
        is AdapterReads.AnotherCar -> "the adapter is $where, so it does not read this car"
    }

internal val AdapterSeen.plugIntoThisCar: String?
    get() = ((this as? AdapterSeen.ConnectedNow)?.reads as? AdapterReads.AnotherCar)?.let {
        "But ${it.whyNotThisCar}. Say so, and ask the user to plug it into this car before you read anything from it."
    }
