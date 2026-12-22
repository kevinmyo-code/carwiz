package app.otto.graph

import app.otto.garage.VinDecode
import app.otto.garage.VinDecoder
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.voice.OttoTool
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class CarToBuyByVinTest {
    private val gtiVin = Vin.parse("2T1BURHE0JC000001")!!
    private val adsVin = Vin.parse("1HGCM82633A004352")!!
    private val otherVin = Vin.parse("19XFC2F59GE000002")!!
    private val decoder = VinDecoder { vin ->
        when (vin) {
            adsVin -> VinDecode.Decoded(CarDetails("Honda", "Accord", 2003, null, null), emptySet())
            otherVin -> VinDecode.Decoded(CarDetails("Honda", "Civic", 2016, null, null), emptySet())
            else -> VinDecode.UnknownVin
        }
    }

    private suspend fun TestScope.phoneAt(car: FakeCar): CallPhone {
        val phone = CallPhone(this, car, decoder)
        phone.graph.garage.load()
        phone.graph.garage.update { it.add(CarId("gti"), "GTI", gtiVin) }
        phone.connect()
        phone.call()
        return phone
    }

    @Test
    fun theVinFromTheAdIsLookedUpBeforeTheAdapterIsIn() = runTest {
        val phone = phoneAt(FakeCar(gtiVin))
        assertContains(phone.toolAnswer(OttoTool.UseAnotherCar, "vin" to "1hgcm-82633-a004352", "reason" to "buying"), "2003 Honda Accord")
        assertContains(phone.ask("What do you know about it?").facts, "2003 Honda Accord")
    }

    @Test
    fun theAdapterConfirmsTheVinFromTheAdAndTheGarageIsAsItWasAfterTheSwitchBack() = runTest {
        val phone = phoneAt(FakeCar(adsVin))
        val garage = phone.graph.garage.garage.value
        phone.toolAnswer(OttoTool.UseAnotherCar, "vin" to adsVin.value, "reason" to "buying")
        assertContains(phone.toolAnswer(OttoTool.ConnectAdapter), "is the VIN the user gave")
        phone.toolAnswer(OttoTool.UseGarageCar)
        assertEquals(garage, phone.graph.garage.garage.value)
    }

    @Test
    fun aCarWithAnotherVinIsToldApartAndItsReadingsBelongToTheVinItGave() = runTest {
        val phone = phoneAt(FakeCar(otherVin))
        phone.toolAnswer(OttoTool.UseAnotherCar, "vin" to adsVin.value, "reason" to "buying")
        assertContains(phone.toolAnswer(OttoTool.ConnectAdapter), "is not the VIN the user gave")
        val facts = phone.ask("Is it a good buy?").facts
        assertContains(facts, "not to pay until all of them agree")
        assertContains(facts, "2016 Honda Civic")
    }

    @Test
    fun theVinOfTheUsersOwnCarStaysOnThatCar() = runTest {
        val phone = phoneAt(FakeCar(gtiVin))
        assertContains(phone.toolAnswer(OttoTool.UseAnotherCar, "vin" to gtiVin.value, "reason" to "buying"), "the user's own GTI")
        assertFalse("guest car" in phone.ask("Which car is this?").facts)
    }
}
