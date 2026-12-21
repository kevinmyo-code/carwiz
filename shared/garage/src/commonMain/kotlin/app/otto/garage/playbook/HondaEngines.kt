package app.otto.garage.playbook

import app.otto.model.CylinderOrder
import app.otto.model.EngineLayout
import app.otto.model.EngineMount
import app.otto.model.EnginePlan
import app.otto.model.NumberedEngine

private fun crosswise(layout: EngineLayout) = NumberedEngine(EnginePlan(layout, EngineMount.Crosswise), CylinderOrder.BankByBank)

internal val HONDA_K20_K24 = EngineFamily(
    name = "Honda K20 or K24",
    cars = listOf(
        CarMatch("Honda", setOf("CR-V"), 2002..2016, liters = 2.4),
        CarMatch("Honda", setOf("Accord"), 2003..2017, liters = 2.4),
        CarMatch("Honda", setOf("Element"), 2003..2011, liters = 2.4),
        CarMatch("Honda", setOf("Civic"), 2006..2011, liters = 2.0),
        CarMatch("Honda", setOf("Civic"), 2012..2015, liters = 2.4),
        CarMatch("Honda", setOf("Civic Si"), 2006..2011, liters = 2.0),
        civicTypeR(2006..2011),
        CarMatch("Acura", setOf("TSX"), 2004..2014, liters = 2.4),
        CarMatch("Acura", setOf("CSX"), 2006..2011),
    ),
    engine = crosswise(EngineLayout.Inline4),
    numbering = OwnerReports(
        listOf(
            "https://ricksfreeautorepairadvice.com/2-4-acura-firing-order/",
            "https://tpautorepair.net/which-cylinder-is-number-1-on-a-honda/",
            "https://en.wikipedia.org/wiki/K20A2",
        ),
    ),
)

internal val HONDA_R18 = EngineFamily(
    name = "Honda R18",
    cars = listOf(CarMatch("Honda", setOf("Civic"), 2006..2015, liters = 1.8)),
    engine = crosswise(EngineLayout.Inline4),
    numbering = OwnerReports(
        listOf(
            "https://www.go-parts.com/garage/obd-p0354-honda-civic-2005-2011",
            "https://www.go-parts.com/garage/obd-p0304-honda-civic-2008-2015",
        ),
    ),
)

internal val HONDA_J35 = EngineFamily(
    name = "Honda J35",
    cars = listOf(
        CarMatch("Honda", setOf("Pilot"), 2009..2015, liters = 3.5),
        CarMatch("Honda", setOf("Accord"), 2013..2017, liters = 3.5),
        CarMatch("Honda", setOf("Odyssey"), 2011..2017, liters = 3.5),
        CarMatch("Honda", setOf("Ridgeline"), 2006..2014, liters = 3.5),
    ),
    engine = crosswise(EngineLayout.V6),
    numbering = OwnerReports(listOf("https://tpautorepair.net/what-is-the-order-of-cylinders-on-a-2012-honda-odyssey/")),
)
