package app.otto.voice

fun toolPorts(readings: CarReadings = FakeCarReadings(), book: CarDetailsBook = NoBook) = ToolPorts(readings, book)
