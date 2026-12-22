package app.otto.garage.playbook

import app.otto.model.CylinderOrder
import app.otto.model.EngineLayout
import app.otto.model.EngineMount
import app.otto.model.EnginePlan
import app.otto.model.IgnitionCoils
import app.otto.model.NumberedEngine

internal val JEEP_4_0 = EngineFamily(
    name = "Jeep 4.0",
    cars = listOf(
        CarMatch("Jeep", setOf("Cherokee"), 1996..2001, liters = 4.0),
        CarMatch("Jeep", setOf("Wrangler"), 1997..2006, liters = 4.0),
        CarMatch("Jeep", setOf("Grand Cherokee"), 1999..2004, liters = 4.0),
    ),
    engine = NumberedEngine(EnginePlan(EngineLayout.Inline6, EngineMount.Lengthwise, coils = IgnitionCoils.Shared, crossflow = false), CylinderOrder.BankByBank),
    numbering = OwnerReports(
        listOf(
            "https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Specifications/" +
                "Mechanical%20Specifications/Firing%20Order/",
        ),
    ),
)

internal val JEEP_PENTASTAR = EngineFamily(
    name = "Jeep 3.6 Pentastar",
    cars = listOf(
        CarMatch("Jeep", setOf("Wrangler", "Wrangler Unlimited"), 2012..2026, liters = 3.6),
        CarMatch("Jeep", setOf("Grand Cherokee"), 2011..2026, liters = 3.6),
    ),
    engine = NumberedEngine(EnginePlan(EngineLayout.V6, EngineMount.Lengthwise), CylinderOrder.Alternating),
    numbering = OwnerReports(listOf("https://charm.li/Jeep/2012/Wrangler%20V6-3.6L/Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Ignition%20System/Firing%20Order/")),
)
