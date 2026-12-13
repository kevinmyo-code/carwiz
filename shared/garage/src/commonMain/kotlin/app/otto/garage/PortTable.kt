package app.otto.garage

data class CheckedPort(val make: String, val model: String, val years: IntRange, val where: String, val source: String)

class PortTable(val entries: List<CheckedPort>) {
    fun find(make: String, model: String, year: Int): CheckedPort? =
        entries.firstOrNull { it.make.sameAs(make) && it.model.sameAs(model) && year in it.years }

    private fun String.sameAs(other: String): Boolean = trim().equals(other.trim(), ignoreCase = true)
}

val checkedPorts = PortTable(entries = emptyList())
