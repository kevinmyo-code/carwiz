package app.otto.cartools

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.voice.VehicleKey

internal sealed interface VehicleLookup {
    data class Ready(val vehicle: VehicleKey) : VehicleLookup

    data class DetailsNeeded(val missing: List<CriticalDetail>) : VehicleLookup

    companion object {
        fun of(details: CarDetails): VehicleLookup = VehicleKey.of(details)?.let(::Ready) ?: DetailsNeeded(
            listOfNotNull(
                CriticalDetail.Make.takeIf { details.make == null },
                CriticalDetail.Model.takeIf { details.model == null },
                CriticalDetail.Year.takeIf { details.year == null },
            ),
        )
    }
}
