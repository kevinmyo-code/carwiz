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

    data class UnknownCar(val built: String? = null, val likely: String? = null, val mayBeThisCar: Boolean = false) : AnotherCar {
        override val where: String
            get() = when {
                mayBeThisCar -> "plugged into a car with a new VIN, and the user has not said if it is this car or a new one"
                likely != null -> "plugged into another car, probably the $likely from the garage"
                built != null -> "plugged into another car, a $built that is not in the garage"
                else -> "plugged into another car, which is not in the garage"
            }
    }
}

val AdapterReads.whyNotThisCar: String?
    get() = when (this) {
        AdapterReads.ThisCar, AdapterReads.NoVin, AdapterReads.NewCar -> null
        AdapterReads.NotReadYet -> "the app has not read yet which car the adapter is plugged into"
        is AdapterReads.UnknownCar if mayBeThisCar -> "the adapter is $where"
        is AdapterReads.AnotherCar -> "the adapter is $where, so it does not read this car"
    }

internal val AdapterSeen.plugIntoThisCar: String?
    get() = ((this as? AdapterSeen.ConnectedNow)?.reads as? AdapterReads.AnotherCar)?.let {
        val ask = if (it is AdapterReads.UnknownCar && it.mayBeThisCar) "which one it is" else "the user to plug it into this car"
        "But ${it.whyNotThisCar}. Say so, and ask $ask before you read anything from it."
    }
