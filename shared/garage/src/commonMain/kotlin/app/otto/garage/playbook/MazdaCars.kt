package app.otto.garage.playbook

internal fun miata(years: IntRange, liters: Double? = null) =
    CarMatch("Mazda", setOf("MX-5", "MX-5 Miata", "Miata"), years, liters = liters)
