package app.otto.voice

sealed interface AdapterSeen {
    data object Unknown : AdapterSeen

    data object Never : AdapterSeen

    data object Before : AdapterSeen

    data class ConnectedNow(val name: String?, val reads: AdapterReads = AdapterReads.ThisCar) : AdapterSeen
}

val AdapterSeen.readsThisCar: Boolean get() = this is AdapterSeen.ConnectedNow && reads == AdapterReads.ThisCar

internal val AdapterSeen.readsAnotherOwnCar: Boolean
    get() = this is AdapterSeen.ConnectedNow && (reads is AdapterReads.GarageCar || reads is AdapterReads.UnknownCar)
