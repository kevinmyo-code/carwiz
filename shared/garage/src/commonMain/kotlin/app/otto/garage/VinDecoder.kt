package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.DecodeWarning
import app.otto.model.Vin

fun interface VinDecoder {
    suspend fun decode(vin: Vin): VinDecode
}

sealed interface VinDecode {
    data class Decoded(val details: CarDetails, val warnings: Set<DecodeWarning>, val factoryAsked: Boolean = true) : VinDecode
    data object UnknownVin : VinDecode
    data class Failed(val problem: LookupProblem) : VinDecode
}

internal val VinDecode.details: CarDetails? get() = (this as? VinDecode.Decoded)?.details

internal fun VinDecode.replaces(earlier: VinDecode?): Boolean = earlier == null || worth >= earlier.worth

private val VinDecode.worth: Int
    get() = when (this) {
        is VinDecode.Failed -> 0
        VinDecode.UnknownVin -> 1
        is VinDecode.Decoded -> 2
    }

enum class LookupProblem { Unreachable, BadAnswer }
