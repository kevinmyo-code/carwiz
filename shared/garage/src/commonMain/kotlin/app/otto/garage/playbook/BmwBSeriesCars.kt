package app.otto.garage.playbook

import app.otto.model.Fuel

internal const val LATEST = 2026
private val S58_TRIMS = setOf("X3 M", "X3 M/M Competition", "X4 M", "X4 M/M Competition")

internal val B46_B48_CARS = listOf(
    CarMatch("BMW", setOf("230i", "230i xDrive", "330i", "330i xDrive", "430i", "430i xDrive", "530i", "530i xDrive"), 2017..LATEST),
    CarMatch("BMW", setOf("228i", "228i xDrive", "228", "M235i", "M235i xDrive", "M235"), 2020..LATEST, liters = 2.0),
    CarMatch("BMW", setOf("X1"), 2016..LATEST, liters = 2.0),
    CarMatch("BMW", setOf("X2", "X3"), 2018..LATEST, liters = 2.0),
    CarMatch("BMW", setOf("X4", "Z4"), 2019..LATEST, liters = 2.0),
)

internal val B58_CARS = listOf(
    CarMatch("BMW", setOf("340i", "340i xDrive"), 2016..2024),
    CarMatch("BMW", setOf("M340i", "M340i xDrive"), 2020..LATEST),
    CarMatch("BMW", setOf("440i", "440i xDrive"), 2017..2020),
    CarMatch("BMW", setOf("M440i", "M440i xDrive"), 2021..LATEST),
    CarMatch("BMW", setOf("M240i", "M240i xDrive", "540i", "540i xDrive"), 2017..LATEST),
    CarMatch("BMW", setOf("740i", "740i xDrive", "740Li", "740Li xDrive"), 2016..LATEST),
    CarMatch("BMW", setOf("840i", "840i xDrive"), 2020..LATEST),
    CarMatch("BMW", setOf("X3"), 2018..LATEST, liters = 3.0, fuel = Fuel.Gasoline, exceptTrims = S58_TRIMS),
    CarMatch("BMW", setOf("X4"), 2019..LATEST, liters = 3.0, fuel = Fuel.Gasoline, exceptTrims = S58_TRIMS),
    CarMatch("BMW", setOf("X5", "X7"), 2019..LATEST, liters = 3.0, fuel = Fuel.Gasoline),
    CarMatch("BMW", setOf("X6"), 2020..LATEST, liters = 3.0, fuel = Fuel.Gasoline),
    CarMatch("BMW", setOf("Z4"), 2020..LATEST, liters = 3.0),
)

internal val M340I_BY_EITHER_NAME = B58_CARS.named("M340i") + B58_CARS.named("340i").madeIn(2023..2024)

internal val FIRST_B58_CARS = B58_CARS.named("340i", "740i", "740Li").madeIn(2016..2019) + B58_CARS.named("440i").madeIn(2017..2020) +
    B58_CARS.named("M240i").madeIn(2017..2021) + B58_CARS.named("540i").madeIn(2017..2019) + B58_CARS.named("X3").madeIn(2018..2019) +
    B58_CARS.named("X4").madeIn(2019..2019)

internal val B58_SUPRA = CarMatch("Toyota", setOf("GR Supra", "Supra"), 2020..LATEST, liters = 3.0)

internal val B58_CARS_AND_SUPRA = B58_CARS + B58_SUPRA

internal fun List<CarMatch>.inEveryTrim(): List<CarMatch> = map { it.copy(exceptTrims = emptySet()) }

internal fun List<CarMatch>.madeIn(years: IntRange): List<CarMatch> = mapNotNull { match ->
    val shared = maxOf(match.years.first, years.first)..minOf(match.years.last, years.last)
    if (shared.isEmpty()) null else match.copy(years = shared)
}

internal fun List<CarMatch>.named(vararg models: String): List<CarMatch> = mapNotNull { match ->
    val kept = match.models.filter { model -> models.any { model.removeSuffix(" xDrive") == it } }.toSet()
    if (kept.isEmpty()) null else match.copy(models = kept)
}
