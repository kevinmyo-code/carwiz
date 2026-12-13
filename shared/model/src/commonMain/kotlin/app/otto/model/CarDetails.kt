package app.otto.model

data class CarDetails(
    val make: String?,
    val model: String?,
    val year: Int?,
    val engine: Engine?,
    val fuel: Fuel?,
    val build: Build = Build.None,
) {
    fun orElse(other: CarDetails) = CarDetails(
        make ?: other.make,
        model ?: other.model,
        year ?: other.year,
        engine ?: other.engine,
        fuel ?: other.fuel,
        build.orElse(other.build),
    )

    companion object {
        val None = CarDetails(null, null, null, null, null)
    }
}

sealed interface Engine {
    data class Combustion(val liters: Double, val cylinders: Int?, val code: String? = null, val induction: Induction? = null) : Engine
    data object ElectricMotor : Engine
}

enum class Induction { Turbocharged, Supercharged, Twincharged }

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
