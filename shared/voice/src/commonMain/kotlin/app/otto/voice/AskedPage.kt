package app.otto.voice

import app.otto.model.CarId

sealed interface AskedPage

enum class AskedScreen(val wire: String) : AskedPage {
    Home("home"),
    Garage("garage"),
    Adapter("adapter"),
    Settings("settings"),
    Memory("memory"),
    PastCalls("past_calls"),
    AddCar("add_car"),
}

data class AskedCarPage(val car: CarId, val screen: AskedCarScreen) : AskedPage

enum class AskedCarScreen(val wire: String) {
    Car("car"),
    Codes("codes"),
    LiveData("live_data"),
    DriveHistory("drive_history"),
    HealthHistory("health_history"),
    Maintenance("maintenance"),
    Logbook("logbook"),
    ServiceIntervals("service_intervals"),
    RepairGuides("repair_guides"),
    CarDetails("car_details"),
    Recalls("recalls"),
    OwnTests("own_tests"),
    LeakCheck("leak_check"),
    ShareScan("share_scan"),
    ShareLogbook("share_logbook"),
}
