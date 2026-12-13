package app.otto.voice

fun toolPorts(readings: CarReadings = FakeCarReadings(), book: CarDetailsBook = NoBook, setup: AdapterSetup = NoSetup) = ToolPorts(readings, book, setup)
