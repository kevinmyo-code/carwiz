package app.otto.garage

sealed interface PortSpot {
    data class At(val where: String) : PortSpot

    data class NoObd2Port(val instead: String) : PortSpot
}

data class CheckedPort(val make: String, val models: Set<String>, val years: IntRange, val spot: PortSpot, val source: String)

class PortTable(val entries: List<CheckedPort>) {
    fun find(make: String, model: String, year: Int): CheckedPort? =
        entries.firstOrNull { entry -> entry.make.sameAs(make) && entry.models.any { it.sameAs(model) } && year in entry.years }

    private fun String.sameAs(other: String): Boolean = trim().equals(other.trim(), ignoreCase = true)
}

val checkedPorts = PortTable(entries = emptyList())
