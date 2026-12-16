package app.otto.ios

import app.otto.garage.LookupProblem
import app.otto.garage.VinDecode
import app.otto.garage.VinDecoder
import app.otto.model.Vin

internal object VinLookupNotBuilt : VinDecoder {
    override suspend fun decode(vin: Vin): VinDecode = VinDecode.Failed(LookupProblem.Unreachable)
}
