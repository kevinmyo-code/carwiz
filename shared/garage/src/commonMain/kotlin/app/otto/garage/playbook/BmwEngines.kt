package app.otto.garage.playbook

import app.otto.model.CylinderOrder
import app.otto.model.EngineLayout
import app.otto.model.EngineMount
import app.otto.model.EnginePlan
import app.otto.model.Fuel
import app.otto.model.NumberedEngine

private const val COILS_IN_THE_1999_MANUAL =
    "https://charm.li/BMW/1999/328i%20%28E46%29%20L6-2793cc%202.8L%20DOHC%20%28M52%20TU%29/Repair%20and%20Diagnosis/Locations/" +
        "Component%20Locations/T_Ignition%20Coils/T6151%20CYL.%201%20Ignition%20Coil/"

private const val INJECTORS_IN_THE_2003_MANUAL =
    "https://charm.li/BMW/2003/325i%20Sedan%20%28E46%29%20L6-2.5L%20%28M54%29/Repair%20and%20Diagnosis/Powertrain%20Management/" +
        "Fuel%20Delivery%20and%20Air%20Induction/Fuel%20Injector/Locations/Y6101%20Cylinder%201/"

private const val FIRING_ORDER_IN_THE_1998_MANUAL =
    "https://charm.li/BMW/1998/328i%20%28E36%29%20L6-2793cc%202.8L%20DOHC%20%28M52%29/Repair%20and%20Diagnosis/Specifications/" +
        "Mechanical%20Specifications/Firing%20Order/"

private const val B58_TRAINING_MANUAL = "https://archive.org/download/BMWTechnicalTrainingDocuments/ST1505%20B58%20Engine/B58%20Engine.pdf"

private fun coilsInTheManualOf(car: String, coil: String) =
    "https://charm.li/BMW/$car/Repair%20and%20Diagnosis/Locations/Component%20Locations/A%20-%20Z%20Component%20List/T_Ignition%20Coils/$coil/"

private val N55_COILS =
    coilsInTheManualOf("2011/335i%20Sedan%20%28E90%29%20L6-3.0L%20Turbo%20%28N55%29", "T6151%20Ignition%20Coil%2C%20Cylinder%201")

private fun six(turbo: Boolean) = NumberedEngine(EnginePlan(EngineLayout.Inline6, EngineMount.Lengthwise, turbo), CylinderOrder.BankByBank)

internal val BMW_M52 = EngineFamily(
    name = "BMW M52 or S52",
    cars = E36_SIXES + E36_M3,
    engine = six(turbo = false),
    numbering = OwnerReports(listOf(FIRING_ORDER_IN_THE_1998_MANUAL)),
)

internal val BMW_M52TU = EngineFamily(
    name = "BMW M52TU",
    cars = E46_M52TU,
    engine = six(turbo = false),
    numbering = OwnerReports(listOf(COILS_IN_THE_1999_MANUAL)),
)

internal val BMW_M54 = EngineFamily(
    name = "BMW M54",
    cars = E46_M54 + listOf(
        CarMatch("BMW", setOf("Z3"), 2001..2002),
        CarMatch("BMW", setOf("Z4"), 2003..2005),
        CarMatch("BMW", setOf("X3"), 2004..2006),
        CarMatch("BMW", setOf("X5"), 2001..2006, liters = 3.0),
        CarMatch("BMW", setOf("525i", "525iA", "530i", "530iA"), 2001..2005),
    ),
    engine = six(turbo = false),
    numbering = OwnerReports(listOf(INJECTORS_IN_THE_2003_MANUAL)),
)

internal val BMW_N52 = EngineFamily(
    name = "BMW N52",
    cars = N52_CARS,
    engine = six(turbo = false),
    numbering = OwnerReports(
        listOf(coilsInTheManualOf("2010/328i%20Sedan%20%28E90%29%20L6-3.0L%20%28N52K%29", "T6151%20Ignition%20Coil%2C%20Cylinder%201")),
    ),
)

internal val BMW_N54_N55 = EngineFamily(
    name = "BMW N54 or N55",
    cars = listOf(
        CarMatch("BMW", setOf("335i", "335xi", "335i xDrive", "335is"), 2007..2015),
        CarMatch("BMW", setOf("435i", "435i xDrive"), 2014..2016),
        CarMatch("BMW", setOf("135i", "135is"), 2008..2013),
        CarMatch("BMW", setOf("535i", "535i xDrive"), 2008..2016),
        CarMatch("BMW", setOf("X5"), 2011..2018, liters = 3.0, fuel = Fuel.Gasoline),
        CarMatch("BMW", setOf("X6"), 2008..2019, liters = 3.0, fuel = Fuel.Gasoline),
    ),
    engine = six(turbo = true),
    numbering = OwnerReports(
        listOf(
            N55_COILS,
            coilsInTheManualOf("2010/335i%20Sedan%20%28E90%29%20L6-3.0L%20Turbo%20%28N54%29", "T6152%20Ignition%20Coil%2C%20Cylinder%202"),
        ),
    ),
)

internal val BMW_B58 = EngineFamily(
    name = "BMW B58",
    cars = B58_CARS_AND_SUPRA,
    engine = six(turbo = true),
    numbering = OwnerReports(listOf(N55_COILS, B58_TRAINING_MANUAL)),
)
