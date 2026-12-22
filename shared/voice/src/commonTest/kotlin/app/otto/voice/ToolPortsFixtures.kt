package app.otto.voice

fun toolPorts(
    readings: CarReadings = FakeCarReadings(),
    book: CarDetailsBook = NoBook,
    setup: AdapterSetup = NoSetup,
    locations: PortLocations = NoPortLocations,
    car: CarSnapshot = CarSnapshot.NoCar,
    maintenance: MaintenanceBook = NoMaintenance,
    issues: KnownIssues = KnownIssues(FakeVehicleKnowledge()),
    playbooks: CodePlaybooks = FakeCodePlaybooks(),
    guides: RepairGuideBook = NoRepairGuides,
    leaks: FluidLeakBook = NoFluidLeaks,
    history: DriveHistoryBook = NoDriveHistory,
) = ToolPorts(readings, book, maintenance, setup, locations, issues, playbooks, guides, leaks, history) { car }
