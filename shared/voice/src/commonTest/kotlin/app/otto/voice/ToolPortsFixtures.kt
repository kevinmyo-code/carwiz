package app.otto.voice

fun toolPorts(
    readings: CarReadings = FakeCarReadings(),
    book: CarDetailsBook = NoBook,
    setup: AdapterSetup = NoSetup,
    locations: PortLocations = NoPortLocations,
    car: CarSnapshot = CarSnapshot.NoCar,
) = ToolPorts(readings, book, setup, locations) { car }
