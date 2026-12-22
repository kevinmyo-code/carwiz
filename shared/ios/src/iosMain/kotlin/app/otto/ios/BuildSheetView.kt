package app.otto.ios

import app.otto.garage.SheetCheck
import app.otto.model.FactoryOption
import app.otto.model.PrintedSheet

class FactoryOptionView internal constructor(val code: String?, val name: String)

class ReadSheetView internal constructor(internal val sheet: PrintedSheet) {
    val options: List<FactoryOptionView> get() = optionViews(sheet.options)
    val leftOut: Int get() = sheet.leftOut

    fun without(at: Int): ReadSheetView = ReadSheetView(sheet.copy(options = sheet.options.filterIndexed { index, _ -> index != at }))

    fun asThisCar(): ReadSheetView = ReadSheetView(sheet.copy(vin = null))
}

class AnotherCarsSheetView internal constructor(val sheetEnds: String, val carEnds: String)

internal fun optionViews(options: List<FactoryOption>): List<FactoryOptionView> = options.map { FactoryOptionView(it.code, it.name) }

internal fun anotherCarsSheetView(check: SheetCheck): AnotherCarsSheetView? = when (check) {
    is SheetCheck.AnotherCar -> AnotherCarsSheetView(check.sheet.value.takeLast(SHOWN_OF_A_VIN), check.car.value.takeLast(SHOWN_OF_A_VIN))
    SheetCheck.Fits, SheetCheck.NoOptions, SheetCheck.UnknownCar -> null
}

private const val SHOWN_OF_A_VIN = 4
