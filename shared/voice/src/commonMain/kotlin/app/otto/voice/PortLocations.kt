package app.otto.voice

interface PortLocations {
    fun find(make: String, model: String, year: Int): PortLocation
}

sealed interface PortLocation {
    data class Found(val where: String) : PortLocation

    data object NotInTable : PortLocation
}
