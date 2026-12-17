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
        val name: String? = null,
    ) : Engine {
        override fun orElse(other: Engine?): Engine {
            if (other !is Combustion || other.liters != liters) return this
            return Combustion(liters, cylinders ?: other.cylinders, code ?: other.code, induction ?: other.induction, name ?: other.name)
        }
    }

    data object ElectricMotor : Engine {
        override fun orElse(other: Engine?): Engine = this
    }
}

enum class Induction {
    Turbocharged,
    Supercharged,
    Twincharged,
    ;

    companion object {
        fun of(turbo: Boolean, supercharged: Boolean): Induction? = when {
            turbo && supercharged -> Twincharged
            turbo -> Turbocharged
            supercharged -> Supercharged
            else -> null
        }
    }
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
