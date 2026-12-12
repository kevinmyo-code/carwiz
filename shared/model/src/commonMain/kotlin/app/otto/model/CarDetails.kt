package app.otto.model

data class CarDetails(
    val make: String?,
    val model: String?,
    val year: Int?,
    val engine: Engine?,
    val fuel: Fuel?,
)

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
