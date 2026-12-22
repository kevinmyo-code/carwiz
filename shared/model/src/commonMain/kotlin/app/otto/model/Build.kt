package app.otto.model

data class Build(
    val trim: String? = null,
    val series: String? = null,
    val body: BodyStyle? = null,
    val drive: Drive? = null,
    val transmission: Transmission? = null,
    val plant: Plant? = null,
    val horsepower: Int? = null,
    val cab: Cab? = null,
    val engineForm: EngineForm? = null,
) {
    fun orElse(other: Build) = Build(
        trim ?: other.trim,
        series ?: other.series,
        body ?: other.body,
        drive ?: other.drive,
        transmission ?: other.transmission,
        plant ?: other.plant,
        horsepower ?: other.horsepower,
        cab ?: other.cab,
        engineForm ?: other.engineForm,
    )

    companion object {
        val None = Build()
    }
}

enum class BodyStyle { Sedan, Coupe, Convertible, Roadster, Hatchback, Wagon, Suv, Crossover, Minivan, Van, Pickup }

enum class Drive { FrontWheel, RearWheel, AllWheel, FourWheel }

data class Transmission(val gearbox: Gearbox, val speeds: Int?)

enum class Gearbox { Automatic, Manual, Cvt, DualClutch, AutomatedManual }

enum class Cab { Regular, Extended, Crew, Mega }

enum class EngineForm { V, Flat }
