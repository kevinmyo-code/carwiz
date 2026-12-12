package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.Vin

fun interface VinDecoder {
    suspend fun decode(vin: Vin): VinDecode
}

sealed interface VinDecode {
    data class Decoded(val details: CarDetails, val checkDigitWrong: Boolean) : VinDecode
    data object UnknownVin : VinDecode
    data class Failed(val problem: LookupProblem) : VinDecode
}

enum class LookupProblem { Unreachable, BadAnswer }
