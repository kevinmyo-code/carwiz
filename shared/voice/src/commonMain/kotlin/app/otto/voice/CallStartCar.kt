package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel

data class CallStartCar(
    val year: Int?,
    val make: String?,
    val model: String?,
    val engineLiters: Double?,
    val fuel: Fuel?,
    val codes: List<String>?,
) {
    companion object {
        fun of(car: CarSnapshot): CallStartCar? = when (car) {
            CarSnapshot.NoCar -> null
            is CarSnapshot.Guest -> of(car.guest.details, car.guest.scan?.codes)
            is CarSnapshot.NotScanned -> of(car.setup.details, null)
            is CarSnapshot.Scanned -> of(car.setup.details, car.codes)
        }

        private fun of(details: CarDetails, codes: List<CarCode>?) = CallStartCar(
            details.year,
            details.make,
            details.model,
            (details.engine as? Engine.Combustion)?.liters,
            details.fuel,
            codes?.map { it.code },
        )
    }
}
