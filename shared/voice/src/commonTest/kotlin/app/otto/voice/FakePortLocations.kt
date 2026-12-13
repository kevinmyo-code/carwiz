package app.otto.voice

class FakePortLocations(private val location: PortLocation) : PortLocations {
    val asked = mutableListOf<Triple<String, String, Int>>()

    override fun find(make: String, model: String, year: Int): PortLocation = location.also { asked += Triple(make, model, year) }
}

object NoPortLocations : PortLocations {
    override fun find(make: String, model: String, year: Int): PortLocation = error("find_obd_port is not set up in this test")
}
