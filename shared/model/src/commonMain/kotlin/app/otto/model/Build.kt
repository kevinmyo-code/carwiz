package app.otto.model

data class Build(
    val trim: String? = null,
    val series: String? = null,
    val body: BodyStyle? = null,
    val drive: Drive? = null,
    val transmission: Transmission? = null,
) {
    fun orElse(other: Build) = Build(
        trim ?: other.trim,
        series ?: other.series,
        body ?: other.body,
        drive ?: other.drive,
        transmission ?: other.transmission,
    )

    companion object {
        val None = Build()
    }
}

enum class BodyStyle { Sedan, Coupe, Convertible, Roadster, Hatchback, Wagon, Suv, Crossover, Minivan, Van, Pickup }

enum class Drive { FrontWheel, RearWheel, AllWheel, FourWheel }

data class Transmission(val gearbox: Gearbox, val speeds: Int?)

enum class Gearbox { Automatic, Manual, Cvt, DualClutch, AutomatedManual }
