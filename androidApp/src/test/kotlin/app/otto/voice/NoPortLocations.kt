package app.otto.voice

object NoPortLocations : PortLocations {
    override fun find(make: String, model: String, year: Int): PortLocation = error("this test looks up no port")
}
