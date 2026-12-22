package app.otto.garage.playbook

import app.otto.model.CylinderOrder
import app.otto.model.EngineLayout
import app.otto.model.EngineMount
import app.otto.model.EnginePlan
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.NumberedEngine

private const val ECOBOOST = "Ford 3.5 EcoBoost"

private const val FIRING_ORDER = "Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Ignition%20System/Firing%20Order"

private fun cylindersInThe2012ManualOf(car: String) = "https://charm.li/Ford/2012/$car/$FIRING_ORDER/Engine%20Cylinder%20Identification/"

private fun vee(layout: EngineLayout, mount: EngineMount, turbo: Boolean) = NumberedEngine(EnginePlan(layout, mount, turbo), CylinderOrder.BankByBank)

internal val FORD_ECOBOOST_TRUCK = EngineFamily(
    name = ECOBOOST,
    cars = listOf(
        CarMatch("Ford", setOf("F-150"), 2011..2014, liters = 3.5, fuel = Fuel.Gasoline),
        CarMatch("Ford", setOf("F-150"), 2015..2017, liters = 3.5, induction = Induction.Turbocharged),
        CarMatch("Ford", setOf("F-150"), 2018..2026, liters = 3.5, fuel = Fuel.Gasoline),
        CarMatch("Ford", setOf("Expedition"), 2015..2026, liters = 3.5),
    ),
    engine = vee(EngineLayout.V6, EngineMount.Lengthwise, turbo = true),
    numbering = OwnerReports(listOf(cylindersInThe2012ManualOf("F%20150%204WD%20V6-3.5L%20Turbo"))),
)

internal val FORD_ECOBOOST_CAR = EngineFamily(
    name = ECOBOOST,
    cars = listOf(CarMatch("Ford", setOf("Taurus", "Explorer"), 2010..2019, liters = 3.5, induction = Induction.Turbocharged)),
    engine = vee(EngineLayout.V6, EngineMount.Crosswise, turbo = true),
    numbering = OwnerReports(listOf(cylindersInThe2012ManualOf("Taurus%20AWD%20V6-3.5L%20Turbo"))),
)

internal val FORD_COYOTE = EngineFamily(
    name = "Ford 5.0 Coyote",
    cars = listOf(
        CarMatch("Ford", setOf("Mustang"), 2011..2026, liters = 5.0),
        CarMatch("Ford", setOf("F-150"), 2011..2026, liters = 5.0),
    ),
    engine = vee(EngineLayout.V8, EngineMount.Lengthwise, turbo = false),
    numbering = OwnerReports(listOf(cylindersInThe2012ManualOf("F%20150%204WD%20V8-5.0L"))),
)

internal val FORD_TRITON = EngineFamily(
    name = "Ford 5.4 Triton",
    cars = listOf(
        CarMatch("Ford", setOf("F-150"), 2004..2010, liters = 5.4),
        CarMatch("Ford", setOf("Expedition"), 2005..2014, liters = 5.4),
    ),
    engine = vee(EngineLayout.V8, EngineMount.Lengthwise, turbo = false),
    numbering = OwnerReports(
        listOf(
            "https://charm.li/Ford/2006/F%20150%202WD%20Pickup%20V8-5.4L%20VIN%205/Repair%20and%20Diagnosis/Specifications/" +
                "Mechanical%20Specifications/Firing%20Order/",
        ),
    ),
)
