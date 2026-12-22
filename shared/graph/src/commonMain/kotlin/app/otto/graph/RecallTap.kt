package app.otto.graph

import app.otto.garage.Garage
import app.otto.model.CarId
import app.otto.voice.VehicleKey

data class RecallTap(val car: VehicleKey) {
    fun carIn(garage: Garage): CarId? = garage.cars.firstOrNull { VehicleKey.of(it.details) == car }?.id

    companion object {
        const val KIND = "recall"

        fun of(data: Map<String, String?>): RecallTap? {
            if (data["kind"] != KIND) return null
            val make = data["make"] ?: return null
            val model = data["model"] ?: return null
            val year = data["model_year"]?.toIntOrNull() ?: return null
            return RecallTap(VehicleKey(make, model, year))
        }
    }
}
