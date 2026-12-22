package app.otto.garage

import app.otto.model.CarId
import app.otto.model.FactoryOption
import app.otto.model.PrintedSheet
import app.otto.model.Vin
import kotlin.time.Instant

data class BuildSheet(val options: List<FactoryOption>, val givenAt: Instant, val vin: Vin? = null) {
    init {
        require(options.size in SIZES) { "a saved build sheet has ${SIZES.first} to ${SIZES.last} options, not ${options.size}" }
    }

    internal fun fits(car: Vin?): Boolean = vin == null || car == null || vin == car

    companion object {
        internal val SIZES = 1..PrintedSheet.MOST_OPTIONS
    }
}

sealed interface SheetCheck {
    data object Fits : SheetCheck

    data object NoOptions : SheetCheck

    data object UnknownCar : SheetCheck

    data class AnotherCar(val sheet: Vin, val car: Vin) : SheetCheck
}

fun Garage.checkBuildSheet(id: CarId, sheet: PrintedSheet): SheetCheck {
    val car = car(id) ?: return SheetCheck.UnknownCar
    val printed = sheet.vin
    return when {
        sheet.options.isEmpty() -> SheetCheck.NoOptions
        printed != null && car.vin != null && printed != car.vin -> SheetCheck.AnotherCar(printed, car.vin)
        else -> SheetCheck.Fits
    }
}

fun Garage.saveBuildSheet(id: CarId, sheet: PrintedSheet, at: Instant): Pair<Garage, SheetCheck> {
    val check = checkBuildSheet(id, sheet)
    val saved = if (check == SheetCheck.Fits) changeCar(id) { it.copy(buildSheet = BuildSheet(sheet.options, at, sheet.vin ?: it.vin)) } else this
    return saved to check
}

fun Garage.removeBuildSheet(id: CarId): Garage = changeCar(id) { it.copy(buildSheet = null) }
