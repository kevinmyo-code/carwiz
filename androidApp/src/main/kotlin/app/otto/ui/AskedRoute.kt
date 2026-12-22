package app.otto.ui

import app.otto.voice.AskedCarPage
import app.otto.voice.AskedCarScreen
import app.otto.voice.AskedPage
import app.otto.voice.AskedScreen

internal fun AskedPage.route(): Route = when (this) {
    AskedScreen.Home -> Route.Home
    AskedScreen.Garage -> Route.Garage
    AskedScreen.Adapter -> Route.Adapter
    AskedScreen.Settings -> Route.Settings
    AskedScreen.Memory -> Route.Memory
    AskedScreen.PastCalls -> Route.PastCalls
    AskedScreen.AddCar -> Route.AddCar()
    is AskedCarPage -> when (screen) {
        AskedCarScreen.Car -> Route.Car(car)
        AskedCarScreen.Codes -> Route.Codes(car)
        AskedCarScreen.LiveData -> Route.LiveData(car)
        AskedCarScreen.DriveHistory -> Route.DriveHistory(car)
        AskedCarScreen.HealthHistory -> Route.HealthHistory(car)
        AskedCarScreen.Maintenance -> Route.Maintenance(car)
        AskedCarScreen.Logbook -> Route.Logbook(car)
        AskedCarScreen.ServiceIntervals -> Route.ServiceIntervals(car)
        AskedCarScreen.RepairGuides -> Route.RepairGuides(car)
        AskedCarScreen.CarDetails -> Route.EditDetails(car)
        AskedCarScreen.Recalls -> Route.Recalls(car)
        AskedCarScreen.OwnTests -> Route.TestResults(car)
        AskedCarScreen.LeakCheck -> Route.LeakCheck(car)
        AskedCarScreen.ShareScan -> Route.ShareScan(Route.Car(car))
        AskedCarScreen.ShareLogbook -> Route.ShareHistory(Route.Logbook(car))
    }
}
