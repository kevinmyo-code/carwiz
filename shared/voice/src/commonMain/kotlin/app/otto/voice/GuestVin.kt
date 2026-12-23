package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.DecodeWarning
import app.otto.model.Vin

sealed interface GuestVin {
    data class OwnCar(val id: CarId, val name: String) : GuestVin

    data class LookedUp(val vin: Vin, val lookup: VinLookup) : GuestVin {
        val decoded: CarDetails? get() = (lookup as? VinLookup.Decoded)?.details
    }
}

sealed interface VinLookup {
    data class Decoded(val details: CarDetails, val warnings: Set<DecodeWarning> = emptySet()) : VinLookup

    data object UnknownVin : VinLookup

    data class Failed(val why: VinLookupProblem) : VinLookup
}

enum class VinLookupProblem { Unreachable, BadAnswer, TooSlow }
