package app.otto.garage.playbook

internal val MIATA_NAMES = setOf("MX-5", "MX-5 Miata", "Miata")

internal fun miata(years: IntRange, liters: Double? = null) =
    CarMatch("Mazda", MIATA_NAMES, years, liters = liters)
