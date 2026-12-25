package app.otto.cartools

import app.otto.garage.AdapterPlace
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.SavedCar
import app.otto.garage.ScanProblem
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.obd.AdapterProfile
import app.otto.voice.AdapterReads
import app.otto.voice.AdapterSeen
import kotlin.test.Test
import kotlin.test.assertEquals

class AdapterSeensTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val unnamed = NearbyAdapter("00:22", null)
    private val remembered = Garage(adapters = mapOf("00:11" to AdapterProfile(identity = "STN2255", stnIdentity = null, replies = emptyMap())))

    @Test
    fun anEmptyAdapterListWithNoLinkMeansNoAdapterHasEverConnected() {
        assertEquals(AdapterSeen.Never, adapterSeen(Garage(), LinkState.Idle, AdapterPlace.PickedCar))
    }

    @Test
    fun aGarageNotLoadedYetIsNotKnownRatherThanNever() {
        assertEquals(AdapterSeen.Unknown, adapterSeen(null, LinkState.Idle, AdapterPlace.PickedCar))
    }

    @Test
    fun aRememberedAdapterThatIsNotConnectedNowMeansOneConnectedBefore() {
        listOf(LinkState.Idle, LinkState.Connecting(obdLink), LinkState.Reconnecting(obdLink, 2), LinkState.Paused(obdLink), LinkState.Lost(obdLink, ScanProblem.LinkLost))
            .forEach { assertEquals(AdapterSeen.Before, adapterSeen(remembered, it, AdapterPlace.PickedCar), "$it") }
    }

    @Test
    fun aConnectedLinkNamesTheAdapter() {
        assertEquals(AdapterSeen.ConnectedNow("OBDLink CX"), adapterSeen(remembered, LinkState.Connected(obdLink), AdapterPlace.PickedCar))
        assertEquals(AdapterSeen.ConnectedNow(null), adapterSeen(Garage(), LinkState.Connected(unnamed), AdapterPlace.PickedCar))
    }

    @Test
    fun aConnectedAdapterSaysWhichCarItIsIn() {
        val accord = SavedCar(CarId("accord"), "Accord", vin = null, scans = emptyList())
        val seen = mapOf(
            AdapterPlace.PickedCar to AdapterReads.ThisCar,
            AdapterPlace.CarWithoutVin to AdapterReads.NoVin,
            AdapterPlace.NotReadYet to AdapterReads.NotReadYet,
            AdapterPlace.NewCar to AdapterReads.NewCar,
            AdapterPlace.GarageCar(accord) to AdapterReads.GarageCar("Accord"),
            AdapterPlace.GuestCar to AdapterReads.GuestCar,
            AdapterPlace.UnknownCar() to AdapterReads.UnknownCar(),
            AdapterPlace.UnknownCar(likely = accord, mayBePicked = true) to AdapterReads.UnknownCar(mayBeThisCar = true),
            AdapterPlace.UnknownCar(CarDetails("Honda", "Accord", 2019, engine = null, fuel = null), accord) to AdapterReads.UnknownCar("2019 Honda Accord", "Accord"),
        )
        seen.forEach { (place, reads) ->
            assertEquals(AdapterSeen.ConnectedNow("OBDLink CX", reads), adapterSeen(remembered, LinkState.Connected(obdLink), place), "$place")
        }
    }
}
