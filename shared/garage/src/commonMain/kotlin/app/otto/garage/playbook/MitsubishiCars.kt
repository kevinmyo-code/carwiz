package app.otto.garage.playbook

import app.otto.model.Induction

internal const val MITSUBISHI = "Mitsubishi"

internal val EVO_X_NAMES = setOf(
    "Lancer Evolution",
    "Lancer Evolution X",
    "Lancer Evo",
    "Lancer Evo X",
    "Evolution",
    "Evolution X",
    "Evo",
    "Evo X",
    "Evo 10",
)

internal val EVO_8_AND_9_NAMES = setOf(
    "Lancer Evolution",
    "Lancer Evolution VIII",
    "Lancer Evolution IX",
    "Lancer Evo",
    "Evolution",
    "Evolution VIII",
    "Evolution IX",
    "Evo",
    "Evo VIII",
    "Evo IX",
    "Evo 8",
    "Evo 9",
)

internal fun evo8And9(years: IntRange) = CarMatch(MITSUBISHI, EVO_8_AND_9_NAMES, years)

internal fun evoX(years: IntRange) = CarMatch(MITSUBISHI, EVO_X_NAMES, years)

internal fun ralliart(years: IntRange) = listOf(
    CarMatch(MITSUBISHI, setOf("Lancer Ralliart", "Lancer Sportback Ralliart", "Ralliart"), years),
    CarMatch(MITSUBISHI, setOf("Lancer", "Lancer Sportback"), years, liters = 2.0, induction = Induction.Turbocharged),
)

internal fun lancer(years: IntRange, liters: Double? = null) = CarMatch(MITSUBISHI, setOf("Lancer"), years, liters)

internal fun lancerAndSportback(years: IntRange, liters: Double? = null) =
    CarMatch(MITSUBISHI, setOf("Lancer", "Lancer Sportback"), years, liters)

internal fun outlander(years: IntRange, liters: Double? = null) = CarMatch(MITSUBISHI, setOf("Outlander"), years, liters)

internal fun outlanderSport(years: IntRange, liters: Double? = null) =
    CarMatch(MITSUBISHI, setOf("Outlander Sport", "RVR"), years, liters)

internal fun mitsubishi(model: String, years: IntRange, liters: Double? = null) = CarMatch(MITSUBISHI, setOf(model), years, liters)
