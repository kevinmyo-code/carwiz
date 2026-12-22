package app.otto.garage.playbook

import app.otto.model.Fuel
import app.otto.model.Induction

internal val FIRST_ECOBOOST_35_F150 = listOf(
    CarMatch("Ford", setOf("F-150"), 2011..2014, liters = 3.5, fuel = Fuel.Gasoline),
    CarMatch("Ford", setOf("F-150"), 2015..2016, liters = 3.5, induction = Induction.Turbocharged),
)

internal val ECOBOOST_35_F150 = FIRST_ECOBOOST_35_F150 + listOf(
    CarMatch("Ford", setOf("F-150"), 2017..2017, liters = 3.5, induction = Induction.Turbocharged),
    CarMatch("Ford", setOf("F-150"), 2018..2020, liters = 3.5, fuel = Fuel.Gasoline),
)
