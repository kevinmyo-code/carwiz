package app.otto.voice

fun toolPorts(
    readings: CarReadings = FakeCarReadings(),
    book: CarDetailsBook = NoBook,
    setup: AdapterSetup = NoSetup,
    locations: PortLocations = NoPortLocations,
    car: CarSnapshot = CarSnapshot.NoCar,
    issues: KnownIssues = KnownIssues(FakeVehicleKnowledge()),
) = ToolPorts(readings, book, setup, locations, issues) { car }
