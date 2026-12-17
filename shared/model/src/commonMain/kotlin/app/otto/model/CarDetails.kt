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
        engine?.orElse(other.engine) ?: other.engine,
        fuel ?: other.fuel,
        build.orElse(other.build),
    )

    companion object {
        val None = CarDetails(null, null, null, null, null)
    }
}

sealed interface Engine {
    fun orElse(other: Engine?): Engine

    data class Combustion(
        val liters: Double,
        val cylinders: Int?,
        val code: String? = null,
        val induction: Induction? = null,
        val family: String? = null,
    ) : Engine {
        override fun orElse(other: Engine?): Engine {
            if (other !is Combustion || other.liters != liters) return this
            return Combustion(liters, cylinders ?: other.cylinders, code ?: other.code, induction ?: other.induction, family ?: other.family)
        }
    }

    data object ElectricMotor : Engine {
        override fun orElse(other: Engine?): Engine = this
    }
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
