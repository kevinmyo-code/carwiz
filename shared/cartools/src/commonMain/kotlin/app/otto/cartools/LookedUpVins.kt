package app.otto.cartools

import app.otto.garage.LookupProblem
import app.otto.garage.VinDecode
import app.otto.garage.withTurbosFrom
import app.otto.model.Vin
import app.otto.voice.GuestVin
import app.otto.voice.VinLookup
import app.otto.voice.VinLookupProblem

internal fun lookedUp(vin: Vin, decode: VinDecode): GuestVin.LookedUp = GuestVin.LookedUp(
    vin,
    when (decode) {
        is VinDecode.Decoded -> VinLookup.Decoded(decode.details.withTurbosFrom(vin), decode.warnings)
        VinDecode.UnknownVin -> VinLookup.UnknownVin
        is VinDecode.Failed -> VinLookup.Failed(
            when (decode.problem) {
                LookupProblem.Unreachable -> VinLookupProblem.Unreachable
                LookupProblem.BadAnswer -> VinLookupProblem.BadAnswer
            },
        )
    },
)
