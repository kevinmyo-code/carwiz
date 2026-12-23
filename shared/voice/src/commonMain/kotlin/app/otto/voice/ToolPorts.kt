package app.otto.voice

data class ToolPorts(
    val readings: CarReadings,
    val book: CarDetailsBook,
    val maintenance: MaintenanceBook,
    val setup: AdapterSetup,
    val locations: PortLocations,
    val issues: KnownIssues,
    val playbooks: CodePlaybooks,
    val guides: RepairGuideBook,
    val leaks: FluidLeakBook,
    val history: DriveHistoryBook,
    val checkup: AppCheckup,
    val car: () -> CarSnapshot,
)
