package app.otto.ui

import app.otto.model.CarId
import app.otto.voice.AskedCarPage
import app.otto.voice.AskedCarScreen
import app.otto.voice.AskedScreen
import kotlin.test.Test
import kotlin.test.assertEquals

class AskedRouteTest {
    private val gti = CarId("gti")

    @Test
    fun eachScreenAskedForByVoiceIsTheOneItsButtonOpens() {
        assertEquals(
            listOf(Route.Home, Route.Garage, Route.Adapter, Route.Settings, Route.Memory, Route.PastCalls, Route.AddCar()),
            AskedScreen.entries.map { it.route() },
        )
        assertEquals(
            listOf(
                Route.Car(gti), Route.Codes(gti), Route.LiveData(gti), Route.DriveHistory(gti), Route.HealthHistory(gti), Route.Maintenance(gti),
                Route.Logbook(gti), Route.ServiceIntervals(gti), Route.RepairGuides(gti), Route.EditDetails(gti), Route.Recalls(gti),
                Route.TestResults(gti), Route.LeakCheck(gti), Route.ShareScan(Route.Car(gti)), Route.ShareHistory(Route.Logbook(gti)),
            ),
            AskedCarScreen.entries.map { AskedCarPage(gti, it).route() },
        )
    }
}
