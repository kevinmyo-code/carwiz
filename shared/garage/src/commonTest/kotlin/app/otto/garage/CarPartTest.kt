package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class CarPartTest {
    private fun partsOf(work: ServiceWork): Set<CarPart> {
        val entry = ServiceEntry(work, DoneWhen.On(LocalDate(2026, 12, 1)), null, EntrySource.App)
        return CarPart.entries.filter { it.holds(entry) }.toSet()
    }

    private fun assertOn(vararg parts: CarPart, words: String) = assertEquals(parts.toSet(), partsOf(checkNotNull(ServiceWork.Described.of(words))), words)

    @Test
    fun eachListedServiceSitsOnOnePart() {
        assertEquals(setOf(CarPart.Tire), partsOf(ServiceWork.Listed(ServiceItem.TireRotation)))
        assertEquals(setOf(CarPart.Tire), partsOf(ServiceWork.Listed(ServiceItem.BrakePads)))
        assertEquals(setOf(CarPart.Hood), partsOf(ServiceWork.Listed(ServiceItem.OilChange)))
    }

    @Test
    fun wordsPlaceAnEntryOnItsPartInAnyCaseAndNumber() {
        assertOn(CarPart.Tire, words = "Four new TIRES")
        assertOn(CarPart.Tire, words = "winter tyre, front left")
        assertOn(CarPart.Tire, words = "Wheel alignment")
        assertOn(CarPart.Tire, words = "front brakes")
        assertOn(CarPart.Hood, words = "New battery")
        assertOn(CarPart.Hood, words = "Spark plugs and coils")
        assertOn(CarPart.Hood, words = "engine air filter")
        assertOn(CarPart.Hood, words = "Serpentine belt")
        assertOn(CarPart.Windshield, words = "Wipers")
        assertOn(CarPart.Headlight, words = "left headlight bulb")
        assertOn(CarPart.TailLight, words = "Right tail-light")
    }

    @Test
    fun aBrakeLightIsATailLightAndNotABrake() {
        assertOn(CarPart.TailLight, words = "Brake light bulb")
        assertOn(CarPart.TailLight, words = "both brake lights")
        assertOn(CarPart.TailLight, CarPart.Tire, words = "Brake light and brake pads")
    }

    @Test
    fun aCabinAirFilterIsNotUnderTheHood() {
        assertOn(words = "Cabin air filter")
        assertOn(CarPart.Hood, words = "Cabin air filter and engine air filter")
    }

    @Test
    fun aLongerNameForSomethingElseHidesTheShortWordInIt() {
        assertOn(words = "Seat belt")
        assertOn(words = "Key fob battery")
        assertOn(words = "Steering wheel cover")
        assertOn(CarPart.Hood, words = "Distributor cap and rotor")
    }

    @Test
    fun aWordInsideAnotherWordPlacesNothing() {
        assertOn(words = "Entire interior, seatbelts, foiled trim")
        assertOn(words = "New floor mats")
    }
}
