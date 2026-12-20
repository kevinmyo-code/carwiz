package app.otto.voice

sealed interface AdapterSeen {
    data object Unknown : AdapterSeen

    data object Never : AdapterSeen

    data object Before : AdapterSeen

    data class ConnectedNow(val name: String?, val reads: AdapterReads = AdapterReads.ThisCar) : AdapterSeen
}

enum class AdapterReads { ThisCar, AnotherCar, NoVin }

val AdapterSeen.readsThisCar: Boolean get() = this is AdapterSeen.ConnectedNow && reads == AdapterReads.ThisCar

