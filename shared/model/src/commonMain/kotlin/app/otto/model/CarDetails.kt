package app.otto.model

data class CarDetails(
    val make: String?,
    val model: String?,
    val year: Int?,
    val engine: Engine?,
    val fuel: Fuel?,
) {
    fun orElse(other: CarDetails) = CarDetails(
        make ?: other.make,
        model ?: other.model,
        year ?: other.year,
        engine ?: other.engine,
        fuel ?: other.fuel,
    )

    companion object {
        val None = CarDetails(null, null, null, null, null)
    }
}

sealed interface Engine {
    data class Combustion(val liters: Double, val cylinders: Int?) : Engine
    data object ElectricMotor : Engine
}

enum class Fuel {
    Gasoline,
    Diesel,
    Hybrid,
    PlugInHybrid,
    Electric,
    FlexFuel,
    NaturalGas,
    Propane,
    Hydrogen,
}
