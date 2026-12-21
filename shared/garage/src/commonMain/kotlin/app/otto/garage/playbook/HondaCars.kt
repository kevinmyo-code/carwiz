package app.otto.garage.playbook

import app.otto.model.Induction

internal fun civicCar(years: IntRange, liters: Double? = null) = CarMatch("Honda", setOf("Civic", "Civic Si", "Civic SiR"), years, liters = liters)

internal fun civicTypeR(years: IntRange) = CarMatch("Honda", setOf("Civic Type R"), years)

internal fun turboCivicTypeR(years: IntRange) =
    listOf(civicTypeR(years), CarMatch("Honda", setOf("Civic"), years, liters = 2.0, induction = Induction.Turbocharged))

internal fun delSol(years: IntRange, liters: Double? = null) = CarMatch("Honda", setOf("del Sol", "Civic del Sol"), years, liters = liters)

internal fun hondaCar(model: String, years: IntRange, liters: Double? = null) = CarMatch("Honda", setOf(model), years, liters = liters)

internal fun acuraCar(model: String, years: IntRange) = CarMatch("Acura", setOf(model), years)
