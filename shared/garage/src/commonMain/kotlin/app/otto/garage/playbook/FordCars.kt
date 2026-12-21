package app.otto.garage.playbook

import app.otto.model.Fuel
import app.otto.model.Induction

internal val ECOBOOST_35_F150 = listOf(
    CarMatch("Ford", setOf("F-150"), 2011..2016, liters = 3.5, fuel = Fuel.Gasoline),
    CarMatch("Ford", setOf("F-150"), 2017..2017, liters = 3.5, induction = Induction.Turbocharged),
    CarMatch("Ford", setOf("F-150"), 2018..2020, liters = 3.5, fuel = Fuel.Gasoline),
)

internal const val ASK_IF_IT_IS_THE_ECOBOOST =
    "The 2015 and 2016 F-150 also came with a 3.5L V6 without turbos, which this does not cover, so ask which engine it is if that is not known."
