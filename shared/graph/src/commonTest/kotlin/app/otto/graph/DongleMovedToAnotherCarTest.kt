package app.otto.graph

import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.voice.ModelMessage
import app.otto.voice.OttoTool
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class DongleMovedToAnotherCarTest {
    private val moose = CarId("moose")
    private val truck = CarId("truck")
    private val truckVin = Vin.parse("1HGCM82633A004352")!!
    private val told = CarDetails("Jeep", "Cherokee", 1998, engine = null, fuel = null)
    private val built = CarDetails("Ford", "F-150", 2016, engine = null, fuel = null)
    private val inMoose = FakeCar(vin = null, "03" to "43010133")
    private val inTheTruck = FakeCar(truckVin, "03" to "43010420")

    private suspend fun TestScope.onACallAboutMoose(truckSaved: Boolean = false, truckRead: Vin? = null): CallPhone {
        val phone = CallPhone(this, inMoose, vinDecoder = { VinDecode.Decoded(built, emptySet()) })
        phone.graph.garage.load()
        phone.graph.garage.update { garage ->
            val withTruck = if (truckSaved) garage.add(truck, "Truck", truckRead).tell(truck, built) else garage
            withTruck.add(moose, "Moose").tell(moose, told)
        }
        phone.graph.start()
        phone.connect()
        phone.call()
        return phone
    }

    private suspend fun CallPhone.garage() = graph.garage.load()

    private fun CallPhone.noticesSoFar() = ask("Okay.").conversation.count { it == ModelMessage.AppNoticed.CarMoved }

    @Test
    fun ottoOffersToSwitchByItselfOnceAndSavesNothingOnMoose() = runTest {
        val phone = onACallAboutMoose()
        assertEquals(0, phone.noticesSoFar())
        phone.moveDongleTo(inTheTruck)
        assertEquals(1, phone.noticesSoFar())
        assertContains(phone.ask("Which car is it?").facts, "its VIN says 2016 Ford F-150, which is not in the garage yet")
        assertNull(phone.garage().car(moose)?.vin)
    }

    @Test
    fun sayingYesMovesTheCallToTheSavedCarThatFits() = runTest {
        val phone = onACallAboutMoose(truckSaved = true)
        phone.moveDongleTo(inTheTruck)
        assertContains(phone.ask("Which car is it?").facts, "it is probably the Truck from the garage")
        phone.toolAnswer(OttoTool.ManageCar, "action" to "name_found", "car" to "Truck", saying = "Yes, switch.")
        assertEquals(truck, phone.garage().ownCar)
        assertEquals(truckVin, phone.garage().car(truck)?.vin)
        assertNull(phone.garage().car(moose)?.vin)
    }

    @Test
    fun aCarWithItsVinSavedIsOfferedByItsName() = runTest {
        val phone = onACallAboutMoose(truckSaved = true, truckRead = truckVin)
        phone.moveDongleTo(inTheTruck)
        assertEquals(1, phone.noticesSoFar())
        assertContains(phone.ask("Which car is it?").facts, "plugged into another car from the garage, the Truck")
        assertEquals(moose, phone.garage().ownCar)
    }

    @Test
    fun aCallThatStartsWithTheAdapterInTheOtherCarOffersToo() = runTest {
        val phone = onACallAboutMoose()
        phone.hangUp()
        phone.moveDongleTo(inTheTruck)
        phone.call()
        assertEquals(1, phone.noticesSoFar())
    }
}
